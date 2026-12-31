package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.data.model.InsightDto
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InsightsRepository @Inject constructor(
    private val api: FinosApiService,
) {
    suspend fun list(): Result<List<InsightDto>> = safeApiCall {
        api.getInsights()
    }

    suspend fun acknowledge(id: String): Result<InsightDto> = safeApiCall {
        api.ackInsight(id)
    }
}
