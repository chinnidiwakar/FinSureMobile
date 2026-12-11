package com.finsure.mobile.core.network

import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

/**
 * Runs an API call and maps transport failures onto [ApiError] so the UI never has to
 * understand Retrofit/OkHttp exception types.
 */
suspend fun <T> safeApiCall(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: HttpException) {
    val error = when (e.code()) {
        401 -> ApiError.Unauthorized
        else -> ApiError.Http(e.code(), e.response()?.errorBody()?.string())
    }
    Result.failure(ApiException(error, e))
} catch (e: IOException) {
    Result.failure(ApiException(ApiError.Network, e))
} catch (e: Exception) {
    Result.failure(ApiException(ApiError.Unknown, e))
}
