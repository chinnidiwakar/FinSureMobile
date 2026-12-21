package com.finsure.mobile.core.network

sealed interface ApiError {
    data object Unauthorized : ApiError
    data class Network(val detail: String? = null) : ApiError
    data class Http(val code: Int, val body: String? = null) : ApiError
    data object Unknown : ApiError
}

class ApiException(
    val error: ApiError,
    cause: Throwable? = null,
) : Exception(messageFor(error), cause)

private fun messageFor(error: ApiError): String = when (error) {
    ApiError.Unauthorized -> "Your session expired. Please sign in again."
    is ApiError.Network -> error.detail ?: "Can't reach the server. Check your connection."
    is ApiError.Http -> when (error.code) {
        400 -> "Check the details and try again."
        403 -> "You don't have access to this."
        404 -> "Not found."
        409 -> "This item is still in use — deactivate or detach it instead."
        429 -> "Too many requests. Wait a moment and retry."
        in 500..599 -> "The server had a problem (${error.code})."
        else -> "Request failed (${error.code})."
    }
    ApiError.Unknown -> "Something went wrong."
}

fun ApiError.userMessage(): String = messageFor(this)

fun Throwable.userMessage(): String = when (this) {
    is ApiException -> messageFor(error)
    else -> localizedMessage ?: "Something went wrong."
}
