package com.finsure.mobile.core.sms

/** One inbox SMS, already reduced to what the ingest endpoint takes. */
data class InboxSms(
    val sender: String,
    val body: String,
    val dateMillis: Long,
)

/** What a backfill did, in the original app's terms: matched senders, accepted posts, failures. */
data class SmsBackfillResult(
    val matched: Int = 0,
    val forwarded: Int = 0,
    val failed: Int = 0,
    /** Non-accepted posts the server refused/skipped without a transient error. */
    val skipped: Int = 0,
    val error: String? = null,
)
