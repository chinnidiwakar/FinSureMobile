package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.data.model.NetWorthPointDto
import com.finsure.mobile.data.model.PortfolioAllocationDto
import com.finsure.mobile.data.model.PortfolioPerformanceDto
import com.finsure.mobile.data.model.PortfolioSummaryDto
import com.finsure.mobile.data.model.PortfolioXrayDto
import com.finsure.mobile.data.model.TargetInputDto
import com.finsure.mobile.data.model.TargetsUpdateRequest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InvestmentsRepository @Inject constructor(
    private val api: FinosApiService,
) {
    suspend fun portfolio(): Result<PortfolioSummaryDto> = safeApiCall { api.getPortfolio() }

    suspend fun netWorthHistory(): Result<List<NetWorthPointDto>> = safeApiCall {
        api.getNetWorthHistory()
    }

    suspend fun holdings(accountsOnly: Boolean = false): Result<List<HoldingDto>> = safeApiCall {
        api.getHoldings(accountsOnly = accountsOnly)
    }

    suspend fun analyticsPerformance(period: String = "1Y"): Result<PortfolioPerformanceDto> =
        safeApiCall { api.getPortfolioPerformance(period) }

    suspend fun analyticsXray(): Result<PortfolioXrayDto> = safeApiCall { api.getPortfolioXray() }

    suspend fun analyticsAllocation(): Result<PortfolioAllocationDto> =
        safeApiCall { api.getPortfolioAllocation() }

    suspend fun saveTargets(targets: List<TargetInputDto>): Result<PortfolioAllocationDto> =
        safeApiCall { api.savePortfolioTargets(TargetsUpdateRequest(targets)) }
}
