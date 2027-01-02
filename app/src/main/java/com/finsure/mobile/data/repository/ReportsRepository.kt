package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.data.model.DashboardSummaryDto
import com.finsure.mobile.data.model.MonteCarloRequestDto
import com.finsure.mobile.data.model.MonteCarloResponseDto
import com.finsure.mobile.data.model.RetirementPlanDto
import com.finsure.mobile.data.model.RetirementProjectionDto
import com.finsure.mobile.data.model.SpendSummaryDto
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportsRepository @Inject constructor(
    private val api: FinosApiService,
) {
    suspend fun spendSummary(month: String): Result<SpendSummaryDto> = safeApiCall {
        api.getSpendSummary(month)
    }

    suspend fun retirementPlan(): Result<RetirementProjectionDto> = safeApiCall {
        api.getRetirementPlan()
    }

    suspend fun saveRetirementPlan(plan: RetirementPlanDto): Result<RetirementProjectionDto> = safeApiCall {
        api.saveRetirementPlan(plan)
    }

    suspend fun monteCarlo(request: MonteCarloRequestDto): Result<MonteCarloResponseDto> = safeApiCall {
        api.runMonteCarlo(request)
    }

    suspend fun dashboardSummary(): Result<DashboardSummaryDto> = safeApiCall {
        api.getDashboardSummary()
    }
}
