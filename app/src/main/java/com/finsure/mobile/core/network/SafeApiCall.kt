package com.finsure.mobile.core.network

import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.net.UnknownServiceException
import javax.net.ssl.SSLException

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
    val detail = when {
        e.message?.contains("Invalid server URL", ignoreCase = true) == true ->
            "Server URL isn't configured or is invalid. Set it on Login or in Settings."
        e is UnknownHostException -> {
            val host = e.message?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
            "Can't find the server host$host. Check the URL and your internet/DNS."
        }
        e is SocketTimeoutException ->
            "Timed out waiting for the server to respond."
        e is SSLException ->
            "Secure (HTTPS/TLS) connection to the server failed."
        e is UnknownServiceException ->
            "HTTP (non-HTTPS) connections are blocked in release builds. Use https://."
        else -> "Can't reach the server. Check your connection."
    }
    Result.failure(ApiException(ApiError.Network(detail), e))
} catch (e: Exception) {
    Result.failure(ApiException(ApiError.Unknown, e))
}
