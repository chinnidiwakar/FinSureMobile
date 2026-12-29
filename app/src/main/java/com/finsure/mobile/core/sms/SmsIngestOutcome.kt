package com.finsure.mobile.core.sms

/**
 * How FinOS classified an SMS ingest post. Mirrors the backend's `status` values
 * while collapsing them into the three retry-relevant buckets plus unknown.
 */
enum class SmsIngestOutcome {
    /** Parsed, stored, merged into an existing event, or a benign duplicate. */
    ACCEPTED,

    /** Server-side transient failure — safe to retry with backoff. */
    RETRYABLE,

    /** Server understood the SMS but rejected/skipped it — retrying will not help. */
    NON_RETRYABLE,

    /** Blank or unrecognised status — treated conservatively as non-retryable. */
    UNKNOWN,
}

object SmsIngestOutcomeClassifier {
    val ACCEPTED_STATUSES = setOf("parsed", "ok", "inserted", "merged", "duplicate")
    val NON_RETRYABLE_STATUSES = setOf("unresolved_account", "skipped")

    fun classify(status: String?): SmsIngestOutcome {
        val normalized = status?.trim()?.lowercase().orEmpty()
        return when {
            normalized.isEmpty() -> SmsIngestOutcome.UNKNOWN
            normalized in ACCEPTED_STATUSES -> SmsIngestOutcome.ACCEPTED
            normalized == "error" -> SmsIngestOutcome.RETRYABLE
            normalized in NON_RETRYABLE_STATUSES -> SmsIngestOutcome.NON_RETRYABLE
            else -> SmsIngestOutcome.UNKNOWN
        }
    }
}
