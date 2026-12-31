package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.SessionPreferences
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.core.network.userMessage
import com.finsure.mobile.data.model.BillDto
import com.finsure.mobile.data.model.ConnectionsResponseDto
import com.finsure.mobile.data.model.DashboardSummaryDto
import com.finsure.mobile.data.model.InsightDto
import com.finsure.mobile.data.model.NetWorthPointDto
import com.finsure.mobile.data.model.PortfolioSummaryDto
import com.finsure.mobile.data.model.RecurringListDto
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class DashboardSnapshot(
    val summary: DashboardSummaryDto = DashboardSummaryDto(),
    val netWorthHistory: List<NetWorthPointDto> = emptyList(),
    val portfolio: PortfolioSummaryDto = PortfolioSummaryDto(),
    val bills: List<BillDto> = emptyList(),
    val recurring: RecurringListDto = RecurringListDto(),
    val connections: ConnectionsResponseDto = ConnectionsResponseDto(),
    val usedCategories: List<String> = emptyList(),
    val insights: List<InsightDto> = emptyList(),
    val failedSections: Set<String> = emptySet(),
    val sectionErrors: List<String> = emptyList(),
) {
    val latestAssets: Double
        get() = netWorthHistory.lastOrNull()?.totalAssets
            ?: (summary.accounts.filter { it.isAsset }.sumOf { it.balanceInr } + summary.totalInvestments)

    val latestLiabilities: Double
        get() = netWorthHistory.lastOrNull()?.totalLiabilities
            ?: (summary.accounts.filter { !it.isAsset }.sumOf { kotlin.math.abs(it.balanceInr) } +
                summary.unlinkedLoanLiabilities)
}

@Singleton
class DashboardRepository @Inject constructor(
    private val api: FinosApiService,
    private val prefs: SessionPreferences,
) {
    val isPrivacyMaskedFlow: Flow<Boolean> = prefs.isPrivacyMaskedFlow
    val isPrivacyMaskedState: StateFlow<Boolean> = prefs.isPrivacyMaskedState

    suspend fun setPrivacyMasked(masked: Boolean) {
        prefs.setPrivacyMasked(masked)
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        prefs.setDarkTheme(isDark)
    }

    /**
     * Fetches every dashboard section concurrently. Each section is independent, so one
     * failing endpoint (e.g. bills) never blanks the whole dashboard.
     */
    suspend fun fetchDashboardSnapshot(): DashboardSnapshot = coroutineScope {
        val summaryD = async { safeApiCall { api.getDashboardSummary() } }
        val historyD = async { safeApiCall { api.getNetWorthHistory() } }
        val portfolioD = async { safeApiCall { api.getPortfolio() } }
        val billsD = async { safeApiCall { api.getBills() } }
        val recurringD = async { safeApiCall { api.getRecurring() } }
        val connectionsD = async { safeApiCall { api.getConnections() } }
        val categoriesD = async { safeApiCall { api.getUsedCategories() } }
        val insightsD = async { safeApiCall { api.getInsights() } }

        val summary = summaryD.await()
        val history = historyD.await()
        val portfolio = portfolioD.await()
        val bills = billsD.await()
        val recurring = recurringD.await()
        val connections = connectionsD.await()
        val categories = categoriesD.await()
        val insights = insightsD.await()

        val failed = mutableSetOf<String>()
        val errors = mutableListOf<String>()

        fun record(name: String, result: Result<*>) {
            result.exceptionOrNull()?.let {
                failed += name
                errors += "$name: ${it.userMessage()}"
            }
        }
        record("Overview", summary)
        record("Net worth", history)
        record("Investments", portfolio)
        record("Bills", bills)
        record("Recurring", recurring)
        record("Connections", connections)
        record("Categories", categories)
        record("Insights", insights)

        DashboardSnapshot(
            summary = summary.getOrNull() ?: DashboardSummaryDto(),
            netWorthHistory = history.getOrDefault(emptyList()),
            portfolio = portfolio.getOrDefault(PortfolioSummaryDto()),
            bills = bills.getOrDefault(emptyList()),
            recurring = recurring.getOrDefault(RecurringListDto()),
            connections = connections.getOrDefault(ConnectionsResponseDto()),
            usedCategories = categories.getOrDefault(emptyList()),
            insights = insights.getOrDefault(emptyList()),
            failedSections = failed,
            sectionErrors = errors,
        )
    }
}
