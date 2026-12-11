package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.data.model.ConnectionsResponseDto
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConnectionsRepository @Inject constructor(
    private val api: FinosApiService,
) {
    suspend fun connections(): Result<ConnectionsResponseDto> = safeApiCall {
        api.getConnections()
    }
}
