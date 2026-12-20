package com.finsure.mobile.core.notifications

import android.content.Context
import com.finsure.mobile.core.network.SessionPreferences
import com.finsure.mobile.data.repository.BillsRepository
import com.finsure.mobile.data.repository.HoldingsRepository
import com.finsure.mobile.data.repository.TransactionsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Checks FinOS for newly parsed credit card statements and newly fetched
 * transactions, emitting local Android notifications without requiring FCM.
 *
 * The first run establishes a silent baseline so existing history is never spammed.
 */
@Singleton
class ActivityAlertChecker @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefs: SessionPreferences,
    private val billsRepository: BillsRepository,
    private val transactionsRepository: TransactionsRepository,
    private val holdingsRepository: HoldingsRepository,
) {
    suspend fun check() {
        val signedIn = prefs.hasSignedInFlow.first()
        val alertsEnabled = prefs.alertsEnabledFlow.first()
        val serverUrl = prefs.currentServerUrl()
        if (!signedIn || !alertsEnabled || serverUrl.isBlank()) return

        val bills = billsRepository.list().getOrNull() ?: return
        val txns = transactionsRepository.list(page = 1, pageSize = 50).getOrNull()?.items ?: return

        val openCcStatements = bills.filter { it.kind == "cc_statement" && it.status == "open" }
        val nonManualTxns = txns.filter { it.source != "manual" }

        val currentBillIds = openCcStatements.map { it.id }.toSet()
        val currentTxnIds = nonManualTxns.map { it.id }.toSet()

        if (!prefs.isAlertsInitialized()) {
            prefs.saveAlertBaseline(currentBillIds, currentTxnIds)
            return
        }

        val seenBillIds = prefs.getSeenBillIds()
        val seenTxnIds = prefs.getSeenTxnIds()

        val newStatements = openCcStatements.filter { it.id !in seenBillIds }
        val newTxns = nonManualTxns.filter { it.id !in seenTxnIds }

        if (newStatements.isNotEmpty()) {
            newStatements.take(3).forEach { bill ->
                FinSureNotifier.notifyStatement(context, bill)
            }
        }

        if (newTxns.isNotEmpty()) {
            val holdings = holdingsRepository.list().getOrNull().orEmpty()
                .associateBy { it.id }
            newTxns.groupBy { it.accountId }.forEach { (accountId, rows) ->
                val holding = holdings[accountId]
                val label = when {
                    holding == null -> "account"
                    holding.nickname.isNotBlank() -> holding.nickname
                    !holding.institution.isNullOrBlank() -> holding.institution
                    else -> "account"
                }
                FinSureNotifier.notifyNewTransactions(context, accountId, label, rows.size)
            }
        }

        prefs.saveAlertBaseline(
            billIds = currentBillIds + seenBillIds,
            txnIds = currentTxnIds + seenTxnIds,
        )
    }
}
