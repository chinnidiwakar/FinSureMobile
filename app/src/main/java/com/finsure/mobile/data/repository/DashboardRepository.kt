package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.SessionPreferences
import com.finsure.mobile.data.model.DashboardSummaryDto
import com.finsure.mobile.data.model.NetWorthPointDto
import com.finsure.mobile.data.model.PortfolioSummaryDto
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

data class DashboardSnapshot(
    val summary: DashboardSummaryDto,
    val netWorthHistory: List<NetWorthPointDto>,
    val portfolio: PortfolioSummaryDto,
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
            DashboardSnapshot(
                summary = summaryDeferred.await(),
                netWorthHistory = historyDeferred.await(),
                portfolio = portfolioDeferred.await(),
            )
        }
    }
}
