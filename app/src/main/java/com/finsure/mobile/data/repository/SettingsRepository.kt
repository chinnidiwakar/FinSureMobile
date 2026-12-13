package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.data.model.ChangePasswordRequest
import com.finsure.mobile.data.model.DobRequest
import com.finsure.mobile.data.model.StatementSecretsStatusDto
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(
    private val api: FinosApiService,
) {
    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> =
        safeApiCall {
            api.changePassword(ChangePasswordRequest(currentPassword, newPassword))
        }

    suspend fun statementSecretsStatus(): Result<StatementSecretsStatusDto> = safeApiCall {
        api.getStatementSecretsStatus()
    }

    suspend fun setStatementDob(dobIso: String): Result<Unit> = safeApiCall {
        val resp = api.setStatementDob(DobRequest(dobIso.trim()))
        if (!resp.isSuccessful) error("HTTP ${resp.code()}")
    }

    suspend fun clearStatementDob(): Result<Unit> = safeApiCall {
        val resp = api.clearStatementDob()
        if (!resp.isSuccessful) error("HTTP ${resp.code()}")
    }
}
