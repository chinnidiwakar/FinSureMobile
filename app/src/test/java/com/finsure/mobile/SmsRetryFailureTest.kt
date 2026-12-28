package com.finsure.mobile.core.sms

import org.junit.Assert.assertEquals
import org.junit.Test

class SmsRetryFailureTest {
    @Test
    fun logsHighSeverityWhenRetryCannotBeQueued() {
        val messages = mutableListOf<String>()
        reportRetrySchedulingFailure(false) { messages += it }
        assertEquals(listOf("SMS retry could not be queued"), messages)
    }

    @Test
    fun doesNotLogWhenRetryIsQueued() {
        val messages = mutableListOf<String>()
        reportRetrySchedulingFailure(true) { messages += it }
        assertEquals(emptyList<String>(), messages)
    }
}
