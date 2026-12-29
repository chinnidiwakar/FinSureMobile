package com.finsure.mobile.core.sms

import com.finsure.mobile.core.network.ApiError
import com.finsure.mobile.core.network.ApiException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsIngestOutcomeTest {

    @Test
    fun classifiesAcceptedStatuses() {
        for (status in listOf("parsed", "ok", "inserted", "merged", "duplicate", " Parsed ", "OK")) {
            assertEquals(status, SmsIngestOutcome.ACCEPTED, SmsIngestOutcomeClassifier.classify(status))
        }
    }

    @Test
    fun classifiesErrorAsRetryable() {
        assertEquals(SmsIngestOutcome.RETRYABLE, SmsIngestOutcomeClassifier.classify("error"))
        assertEquals(SmsIngestOutcome.RETRYABLE, SmsIngestOutcomeClassifier.classify(" ERROR "))
    }

    @Test
    fun classifiesSkippedAndUnresolvedAsNonRetryable() {
        for (status in listOf("skipped", "unresolved_account", " Skipped ")) {
            assertEquals(status, SmsIngestOutcome.NON_RETRYABLE, SmsIngestOutcomeClassifier.classify(status))
        }
    }

    @Test
    fun blankAndUnknownStatusesAreUnknown() {
        assertEquals(SmsIngestOutcome.UNKNOWN, SmsIngestOutcomeClassifier.classify(null))
        assertEquals(SmsIngestOutcome.UNKNOWN, SmsIngestOutcomeClassifier.classify(""))
        assertEquals(SmsIngestOutcome.UNKNOWN, SmsIngestOutcomeClassifier.classify("   "))
        assertEquals(SmsIngestOutcome.UNKNOWN, SmsIngestOutcomeClassifier.classify("something_new"))
    }

    @Test
    fun retryPolicyForOutcomesIsBoundedToThreeAttempts() {
        assertTrue(shouldRetryOutcome(SmsIngestOutcome.RETRYABLE, 1))
        assertTrue(shouldRetryOutcome(SmsIngestOutcome.RETRYABLE, 2))
        assertFalse(shouldRetryOutcome(SmsIngestOutcome.RETRYABLE, 3))
        assertFalse(shouldRetryOutcome(SmsIngestOutcome.RETRYABLE, 4))
        assertFalse(shouldRetryOutcome(SmsIngestOutcome.ACCEPTED, 1))
        assertFalse(shouldRetryOutcome(SmsIngestOutcome.NON_RETRYABLE, 1))
        assertFalse(shouldRetryOutcome(SmsIngestOutcome.UNKNOWN, 1))
    }

    @Test
    fun retryPolicyForFailuresOnlyRetriesNetworkAnd5xx() {
        assertTrue(shouldRetryFailure(ApiException(ApiError.Network()), 1))
        assertTrue(shouldRetryFailure(ApiException(ApiError.Http(500)), 2))
        assertTrue(shouldRetryFailure(ApiException(ApiError.Http(503)), 1))
        assertFalse(shouldRetryFailure(ApiException(ApiError.Network()), 3))
        assertFalse(shouldRetryFailure(ApiException(ApiError.Http(400)), 1))
        assertFalse(shouldRetryFailure(ApiException(ApiError.Unauthorized), 1))
        assertFalse(shouldRetryFailure(RuntimeException("boom"), 1))
        assertFalse(shouldRetryFailure(null, 1))
    }

    @Test
    fun authAndTransientFailureClassification() {
        assertTrue(isAuthFailure(ApiException(ApiError.Unauthorized)))
        assertTrue(isAuthFailure(ApiException(ApiError.Http(401))))
        assertFalse(isAuthFailure(ApiException(ApiError.Http(403))))
        assertFalse(isAuthFailure(ApiException(ApiError.Network())))
        assertFalse(isAuthFailure(null))

        assertTrue(isTransientFailure(ApiException(ApiError.Network())))
        assertTrue(isTransientFailure(ApiException(ApiError.Http(500))))
        assertFalse(isTransientFailure(ApiException(ApiError.Http(404))))
        assertFalse(isTransientFailure(ApiException(ApiError.Unauthorized)))
    }

    @Test
    fun missingTokenResetsAutoForwardOnlyWhenEnabled() {
        assertTrue(shouldResetAutoForward(autoForwardSms = true, hasToken = false))
        assertFalse(shouldResetAutoForward(autoForwardSms = true, hasToken = true))
        assertFalse(shouldResetAutoForward(autoForwardSms = false, hasToken = false))
    }

    @Test
    fun attemptCounterAdvancesAndCaps() {
        assertEquals(2, nextForwardAttempt(1))
        assertEquals(3, nextForwardAttempt(2))
        assertTrue(hasAttemptsRemaining(1))
        assertTrue(hasAttemptsRemaining(2))
        assertFalse(hasAttemptsRemaining(3))
    }
}
