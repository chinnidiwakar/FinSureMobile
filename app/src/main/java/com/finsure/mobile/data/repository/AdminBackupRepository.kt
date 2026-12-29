package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.ApiError
import com.finsure.mobile.core.network.ApiException
import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.core.util.BackupIo
import com.finsure.mobile.core.util.BackupTooLargeException
import com.finsure.mobile.data.model.ImportBackupResultDto
import com.finsure.mobile.data.model.InviteCodeCreateRequest
import com.finsure.mobile.data.model.InviteCodeCreatedDto
import com.finsure.mobile.data.model.InviteCodeDto
import com.finsure.mobile.data.model.SignupSettingsDto
import com.finsure.mobile.data.model.SignupSettingsUpdateRequest
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AdminBackupRepository @Inject constructor(
    private val api: FinosApiService,
) {
    private var ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    private var maxDownloadBytes: Long = BackupIo.MAX_BACKUP_BYTES

    /** Test seam: inject a dispatcher and a small size cap without touching Hilt. */
    internal constructor(
        api: FinosApiService,
        ioDispatcher: CoroutineDispatcher,
        maxDownloadBytes: Long = BackupIo.MAX_BACKUP_BYTES,
    ) : this(api) {
        this.ioDispatcher = ioDispatcher
        this.maxDownloadBytes = maxDownloadBytes
    }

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
    suspend fun downloadBackupZip(): Result<ByteArray> = withContext(ioDispatcher) {
        val response = try {
            api.exportBackupZip()
        } catch (e: HttpException) {
            val error = if (e.code() == 401) ApiError.Unauthorized else ApiError.Http(e.code(), null)
            return@withContext Result.failure(ApiException(error, e))
        } catch (e: IOException) {
            return@withContext Result.failure(ApiException(ApiError.Network("Couldn't download the backup."), e))
        } catch (e: Exception) {
            return@withContext Result.failure(ApiException(ApiError.Unknown, e))
        }

        if (!response.isSuccessful) {
            val errorBody = runCatching { response.errorBody()?.string() }.getOrNull()
            response.errorBody()?.close()
            val error = if (response.code() == 401) {
                ApiError.Unauthorized
            } else {
                ApiError.Http(response.code(), errorBody)
            }
            return@withContext Result.failure(ApiException(error, HttpException(response)))
        }

        val body = response.body() ?: return@withContext Result.success(ByteArray(0))
        try {
            val bytes = body.use { responseBody ->
                if (responseBody.contentLength() > maxDownloadBytes) {
                    throw BackupTooLargeException(maxDownloadBytes)
                }
                responseBody.byteStream().use { input ->
                    BackupIo.readBytesBounded(input, maxDownloadBytes)
                }
            }
            Result.success(bytes)
        } catch (e: BackupTooLargeException) {
            Result.failure(e)
        } catch (e: IOException) {
            Result.failure(ApiException(ApiError.Network("Couldn't download the backup."), e))
        }
    }

    suspend fun importBackupZip(bytes: ByteArray, fileName: String = "backup.zip"): Result<ImportBackupResultDto> =
        withContext(ioDispatcher) {
            safeApiCall {
                val part = MultipartBody.Part.createFormData(
                    name = "file",
                    filename = fileName,
                    body = bytes.toRequestBody("application/zip".toMediaType()),
                )
                api.importBackupZip(part)
            }
        }
}
