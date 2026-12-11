package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.SessionPreferences
import com.finsure.mobile.data.model.BillDto
import com.finsure.mobile.data.model.ConnectionsResponseDto
import com.finsure.mobile.data.model.DashboardSummaryDto
import com.finsure.mobile.data.model.NetWorthPointDto
import com.finsure.mobile.data.model.PortfolioSummaryDto
import com.finsure.mobile.data.model.RecurringListDto
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

data class DashboardSnapshot(
    val summary: DashboardSummaryDto,
    val netWorthHistory: List<NetWorthPointDto>,
    val portfolio: PortfolioSummaryDto,
    val bills: List<BillDto> = emptyList(),
    val recurring: RecurringListDto = RecurringListDto(),
    val connections: ConnectionsResponseDto = ConnectionsResponseDto(),
    val usedCategories: List<String> = emptyList(),
) {
    val latestAssets: Double
        get() = netWorthHistory.lastOrNull()?.totalAssets
            ?: (summary.accounts.filter { it.isAsset }.sumOf { it.currentBalance } + summary.totalInvestments)

    val latestLiabilities: Double
        get() = netWorthHistory.lastOrNull()?.totalLiabilities
            ?: summary.accounts.filter { !it.isAsset }.sumOf { kotlin.math.abs(it.currentBalance) }
}

@Singleton
class DashboardRepository @Inject constructor(
    private val api: FinosApiService,
    private val prefs: SessionPreferences,
) {
    val isPrivacyMaskedFlow: Flow<Boolean> = prefs.isPrivacyMaskedFlow
    val isDarkThemeFlow: Flow<Boolean?> = prefs.isDarkThemeFlow

    suspend fun setPrivacyMasked(masked: Boolean) {
        prefs.setPrivacyMasked(masked)
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        prefs.setDarkTheme(isDark)
    }

    suspend fun fetchDashboardSnapshot(): Result<DashboardSnapshot> = runCatching {
        coroutineScope {
            val summaryDeferred = async { api.getDashboardSummary() }
            val historyDeferred = async {
                runCatching { api.getNetWorthHistory() }.getOrDefault(emptyList())
            }
            val portfolioDeferred = async {
                runCatching { api.getPortfolio() }.getOrDefault(PortfolioSummaryDto())
            }
            val billsDeferred = async {
                runCatching { api.getBills() }.getOrDefault(emptyList())
            }
            val recurringDeferred = async {
                runCatching { api.getRecurring() }.getOrDefault(RecurringListDto())
            }
            val connectionsDeferred = async {
                runCatching { api.getConnections() }.getOrDefault(ConnectionsResponseDto())
            }
            val categoriesDeferred = async {
                runCatching { api.getUsedCategories() }.getOrDefault(emptyList())
            }
            DashboardSnapshot(
                summary = summaryDeferred.await(),
                netWorthHistory = historyDeferred.await(),
                portfolio = portfolioDeferred.await(),
                bills = billsDeferred.await(),
                recurring = recurringDeferred.await(),
                connections = connectionsDeferred.await(),
                usedCategories = categoriesDeferred.await(),
            )
        }
    }
}
