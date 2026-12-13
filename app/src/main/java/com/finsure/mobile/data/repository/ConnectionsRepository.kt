package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.data.model.AutoSyncUpdateRequest
import com.finsure.mobile.data.model.ConnectionReadDto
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

    suspend fun setAutoSync(connectionId: String, enabled: Boolean): Result<ConnectionReadDto> =
        safeApiCall { api.updateConnectionAutoSync(connectionId, AutoSyncUpdateRequest(enabled)) }

    suspend fun syncNow(connectionId: String): Result<Unit> = safeApiCall {
        api.syncConnection(connectionId)
    }

    suspend fun disconnect(connectionId: String): Result<Unit> = safeApiCall {
        api.deleteConnection(connectionId)
    }
}
