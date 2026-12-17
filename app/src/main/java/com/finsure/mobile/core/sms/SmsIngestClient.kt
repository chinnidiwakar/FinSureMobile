package com.finsure.mobile.core.sms

import com.finsure.mobile.data.repository.SmsIngestRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Forwards inbox SMS to FinOS. One POST per SMS, matching the backend's contract
 * (`POST /v1/ingest/sms` takes a single `{body, sender, received_at}`), and only
 * senders on the backend's pattern list are sent, so the phone uploads bank SMS,
 * not everything in the inbox.
 */
@Singleton
class SmsIngestClient @Inject constructor(
    private val repository: SmsIngestRepository,
) {
    // Same device-side fallback the original app keeps, for when the list can't be fetched.
    private val fallbackPatterns = listOf(
        "jd-axisbk-s", "icicibk", "hdfcbk", "axisbk", "kotakb", "idbi", "idbibk", "yesbnk", "yesbk",
        "sbi", "sbicrd", "onecrd", "fedbnk",
    )

    suspend fun ingest(messages: List<InboxSms>, apiKey: String): SmsBackfillResult {
        val patterns = repository.senderPatterns(apiKey).fold(
            onSuccess = { it },
            onFailure = { return SmsBackfillResult(error = "Could not load sender patterns") },
        ).ifEmpty { fallbackPatterns }

        var matched = 0
        var forwarded = 0
        var failed = 0
        for (sms in messages) {
            val sender = sms.sender.lowercase()
            if (patterns.none { sender.contains(it) }) continue
            matched++
            repository.ingest(apiKey, sms.sender, sms.body, sms.dateMillis).fold(
                onSuccess = { forwarded++ },
                onFailure = { failed++ },
            )
        }
        return SmsBackfillResult(matched = matched, forwarded = forwarded, failed = failed)
    }
}
