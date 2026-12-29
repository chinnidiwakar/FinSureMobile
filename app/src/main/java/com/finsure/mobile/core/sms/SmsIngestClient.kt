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
    companion object {
        // Same device-side fallback the original app keeps, for when the list can't be fetched.
        val FALLBACK_PATTERNS = listOf(
            "jd-axisbk-s", "icicibk", "hdfcbk", "axisbk", "kotakb", "idbi", "idbibk", "yesbnk", "yesbk",
            "sbi", "sbicrd", "onecrd", "fedbnk",
        )

        // The original app's filter: one-time codes come from bank senders too, and must
        // never leave the phone. Kept here, not only server-side, so the secret never travels.
        val SECRET_WORDS = listOf("password", "otp", "verification", "activation", "passcode", "osp", "netsecure")
    }

    suspend fun ingest(messages: List<InboxSms>, apiKey: String): SmsBackfillResult {
        // A blank pattern would match every sender, so it is dropped before matching.
        // An empty *successful* answer means the server has no senders: send nothing.
        // The device fallback is only for when the list could not be fetched at all.
        val patterns = repository.senderPatterns(apiKey).fold(
            onSuccess = { it.map { p -> p.trim() }.filter { it.isNotEmpty() } },
            onFailure = { FALLBACK_PATTERNS },
        )

        var matched = 0
        var forwarded = 0
        var failed = 0
        var skipped = 0
        for (sms in messages) {
            val sender = sms.sender.lowercase()
            if (patterns.none { sender.contains(it) }) continue
            val body = sms.body.lowercase()
            if (SECRET_WORDS.any { body.contains(it) }) continue
            matched++
            repository.ingest(apiKey, sms.sender, sms.body, sms.dateMillis).fold(
                onSuccess = { outcome ->
                    when (outcome) {
                        SmsIngestOutcome.ACCEPTED -> forwarded++
                        SmsIngestOutcome.RETRYABLE -> failed++
                        SmsIngestOutcome.NON_RETRYABLE -> {
                            failed++
                            skipped++
                        }
                        SmsIngestOutcome.UNKNOWN -> failed++
                    }
                },
                // Backfill never auto-retries: transport/HTTP failures are retried manually
                // from the SMS Activity screen instead.
                onFailure = { failed++ },
            )
        }
        return SmsBackfillResult(
            matched = matched,
            forwarded = forwarded,
            failed = failed,
            skipped = skipped,
        )
    }
}
