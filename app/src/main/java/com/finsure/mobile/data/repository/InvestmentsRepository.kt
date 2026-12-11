package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.data.model.NetWorthPointDto
import com.finsure.mobile.data.model.PortfolioSummaryDto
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
        api.getHoldings(accountsOnly)
    }
}
