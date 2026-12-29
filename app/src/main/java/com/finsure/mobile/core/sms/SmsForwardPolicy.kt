package com.finsure.mobile.core.sms

import com.finsure.mobile.core.network.ApiError
import com.finsure.mobile.core.network.ApiException

const val MAX_SMS_FORWARD_ATTEMPTS = 3

/** True when the server rejected the ingest key / session, so cached state is stale. */
fun isAuthFailure(error: Throwable?): Boolean {
    val apiErr = (error as? ApiException)?.error
    return apiErr == ApiError.Unauthorized || (apiErr is ApiError.Http && apiErr.code == 401)
}

/** True for transient transport / 5xx failures that are worth retrying. */
fun isTransientFailure(error: Throwable?): Boolean {
    val apiErr = (error as? ApiException)?.error
    return apiErr is ApiError.Network || (apiErr is ApiError.Http && apiErr.code >= 500)
}

/** Auto-forward must be switched off when enabled without a cached ingest token. */
fun shouldResetAutoForward(autoForwardSms: Boolean, hasToken: Boolean): Boolean =
    autoForwardSms && !hasToken

/** Attempt counter is 1-based and bounded by [MAX_SMS_FORWARD_ATTEMPTS]. */
fun nextForwardAttempt(attempt: Int): Int = attempt.coerceAtLeast(1) + 1

fun hasAttemptsRemaining(attempt: Int): Boolean = attempt.coerceAtLeast(1) < MAX_SMS_FORWARD_ATTEMPTS

/** Retry policy for a completed ingest call: only RETRYABLE statuses retry, up to the cap. */
fun shouldRetryOutcome(outcome: SmsIngestOutcome, attempt: Int): Boolean =
    outcome == SmsIngestOutcome.RETRYABLE && hasAttemptsRemaining(attempt)

/** Retry policy for a transport/HTTP failure: only network/5xx retry, up to the cap. */
fun shouldRetryFailure(error: Throwable?, attempt: Int): Boolean =
    isTransientFailure(error) && hasAttemptsRemaining(attempt)
