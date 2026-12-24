package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.data.model.ImportBackupResultDto
import com.finsure.mobile.data.model.InviteCodeCreateRequest
import com.finsure.mobile.data.model.InviteCodeCreatedDto
import com.finsure.mobile.data.model.InviteCodeDto
import com.finsure.mobile.data.model.SignupSettingsDto
import com.finsure.mobile.data.model.SignupSettingsUpdateRequest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AdminBackupRepository @Inject constructor(
    private val api: FinosApiService,
) {
    // #9 Invite Codes & Global Signup Toggle
    suspend fun signupSettings(): Result<SignupSettingsDto> = safeApiCall { api.getSignupSettings() }

    suspend fun setSignupsEnabled(enabled: Boolean): Result<SignupSettingsDto> = safeApiCall {
        api.updateSignupSettings(SignupSettingsUpdateRequest(enabled))
    }

    suspend fun inviteCodes(): Result<List<InviteCodeDto>> = safeApiCall { api.getInviteCodes() }

    suspend fun createInvite(label: String?, maxUses: Int = 5, expiresInDays: Int = 7): Result<InviteCodeCreatedDto> =
        safeApiCall {
            api.createInviteCode(
                InviteCodeCreateRequest(
                    label = label?.trim()?.takeIf { it.isNotEmpty() },
                    maxUses = maxUses,
                    expiresInDays = expiresInDays,
                ),
            )
        }

    suspend fun revokeInvite(id: String): Result<Unit> = safeApiCall { api.revokeInviteCode(id) }

    // #10 Full Data Export & Restore (ZIP)
    suspend fun downloadBackupZip(): Result<ByteArray> = safeApiCall {
        val resp = api.exportBackupZip()
        if (!resp.isSuccessful) throw HttpException(resp)
        resp.body()?.bytes() ?: ByteArray(0)
    }

    suspend fun importBackupZip(bytes: ByteArray, fileName: String = "backup.zip"): Result<ImportBackupResultDto> =
        safeApiCall {
            val part = MultipartBody.Part.createFormData(
                name = "file",
                filename = fileName,
                body = bytes.toRequestBody("application/zip".toMediaType()),
            )
            api.importBackupZip(part)
        }
}
