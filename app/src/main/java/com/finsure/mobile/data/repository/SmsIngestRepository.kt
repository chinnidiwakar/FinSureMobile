package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.core.sms.SmsIngestOutcome
import com.finsure.mobile.core.sms.SmsIngestOutcomeClassifier
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.data.model.IngestEventDto
import com.finsure.mobile.data.model.SmsIngestRequest
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Talks to FinOS's SMS ingest: the per-person key, the active sender patterns,
 * the per-SMS post, and retrying a failed event.
 *
 * The key is never bundled in the APK: it is minted by the backend for the
 * signed-in person and fetched here, the same way the original KMP app does it.
 * The sender allowlist is the backend's too, so it stays in sync server-side.
 */
@Singleton
class SmsIngestRepository @Inject constructor(
    private val api: FinosApiService,
) {
    // session cookie is attached by the cookie jar; the key only guards the ingest endpoints
    suspend fun token(): Result<String> = safeApiCall { api.getSmsIngestToken().token }

    suspend fun senderPatterns(apiKey: String): Result<List<String>> = safeApiCall {
        api.getSmsSenders(apiKey).senders.map { it.pattern.lowercase() }
    }

    suspend fun ingest(
        apiKey: String,
        sender: String,
        body: String,
        dateMillis: Long,
    ): Result<SmsIngestOutcome> = safeApiCall {
        val res = api.ingestSms(
            apiKey,
            SmsIngestRequest(
                body = body,
                sender = sender,
                receivedAt = CurrencyFormatter.formatIngestTimestamp(dateMillis),
            ),
        )
        SmsIngestOutcomeClassifier.classify(res.status)
    }

    suspend fun activity(channel: String? = "sms", limit: Int = 50): Result<List<IngestEventDto>> =
        safeApiCall { api.getIngestActivity(channel = channel, limit = limit) }

    suspend fun retryEvent(eventId: String): Result<Unit> = safeApiCall {
        api.retryIngestEvent(eventId)
        Unit
    }
}
