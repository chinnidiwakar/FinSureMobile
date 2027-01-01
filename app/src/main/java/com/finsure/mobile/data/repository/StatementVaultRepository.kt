package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.data.model.StatementDocumentDto
import com.finsure.mobile.data.model.VaultAssignRequest
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StatementVaultRepository @Inject constructor(
    private val api: FinosApiService,
) {
    suspend fun list(status: String? = null): Result<List<StatementDocumentDto>> = safeApiCall {
        api.getStatementVault(status?.takeIf { it.isNotBlank() })
    }

    suspend fun assign(id: String, holdingId: String, password: String?): Result<StatementDocumentDto> =
        safeApiCall {
            api.assignStatementDocument(
                id,
                VaultAssignRequest(holdingId, password?.takeIf { it.isNotBlank() }),
            )
        }

    suspend fun delete(id: String): Result<Unit> = safeApiCall {
        val response = api.deleteStatementDocument(id)
        if (!response.isSuccessful) throw HttpException(response)
    }

    suspend fun download(id: String): Result<ByteArray> = safeApiCall {
        val response = api.downloadStatementDocument(id)
        if (!response.isSuccessful) throw HttpException(response)
        response.body()?.bytes() ?: ByteArray(0)
    }

    suspend fun holdings(): Result<List<HoldingDto>> = safeApiCall {
        api.getHoldings(accountsOnly = true)
    }
}
