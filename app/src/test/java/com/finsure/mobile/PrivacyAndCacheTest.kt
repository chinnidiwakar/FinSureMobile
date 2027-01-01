package com.finsure.mobile

import org.junit.Assert.assertEquals
import org.junit.Test

class PrivacyAndCacheTest {

    @Test
    fun settledFxLabelDoesNotDuplicateCurrencyCode() {
        assertEquals("USD 25.00", com.finsure.mobile.core.util.CurrencyFormatter.formatFxSecondary("USD 25.00", "USD"))
        assertEquals("usd 25.00", com.finsure.mobile.core.util.CurrencyFormatter.formatFxSecondary("usd 25.00", "usd"))
        assertEquals("$25.00 USD", com.finsure.mobile.core.util.CurrencyFormatter.formatFxSecondary("$25.00", "USD"))
        assertEquals("25.00", com.finsure.mobile.core.util.CurrencyFormatter.formatFxSecondary("25.00", ""))
    }

    @Test
    fun heldPrivacyRevealUnmasksOnlyWhilePrivacyIsOn() {
        assertEquals(true, com.finsure.mobile.core.designsystem.privacyEffectivelyMasked(privacyOn = true, revealed = false))
        assertEquals(false, com.finsure.mobile.core.designsystem.privacyEffectivelyMasked(privacyOn = true, revealed = true))
        assertEquals(false, com.finsure.mobile.core.designsystem.privacyEffectivelyMasked(privacyOn = false, revealed = false))
        assertEquals(false, com.finsure.mobile.core.designsystem.privacyEffectivelyMasked(privacyOn = false, revealed = true))
        assertEquals(30_000L, com.finsure.mobile.core.designsystem.PRIVACY_REVEAL_MS)
    }

    @Test
    fun privacyRevealRemasksAfterThirtySecondTimeout() {
        assertEquals(false, com.finsure.mobile.core.designsystem.privacyRevealTimedOut(29_999L))
        assertEquals(true, com.finsure.mobile.core.designsystem.privacyRevealTimedOut(30_000L))
        assertEquals(true, com.finsure.mobile.core.designsystem.privacyRevealTimedOut(30_001L))
    }

    @Test
    fun turningPrivacyOffClearsHeldReveal() {
        assertEquals(false, com.finsure.mobile.core.designsystem.privacyRevealedAfterPrivacyChange(privacyOn = false, revealed = true))
        assertEquals(false, com.finsure.mobile.core.designsystem.privacyRevealedAfterPrivacyChange(privacyOn = false, revealed = false))
        assertEquals(true, com.finsure.mobile.core.designsystem.privacyRevealedAfterPrivacyChange(privacyOn = true, revealed = true))
        assertEquals(false, com.finsure.mobile.core.designsystem.privacyRevealedAfterPrivacyChange(privacyOn = true, revealed = false))
    }

    @Test
    fun cancelledOrReleasedGestureDoesNotCountAsHold() {
        assertEquals(
            true,
            com.finsure.mobile.core.designsystem.privacyHoldShouldReveal(
                longPressTimedOut = true,
                gestureCancelled = false,
                pointerStillPressed = true,
            ),
        )
        assertEquals(
            false,
            com.finsure.mobile.core.designsystem.privacyHoldShouldReveal(
                longPressTimedOut = false,
                gestureCancelled = true,
                pointerStillPressed = false,
            ),
        )
        assertEquals(
            false,
            com.finsure.mobile.core.designsystem.privacyHoldShouldReveal(
                longPressTimedOut = true,
                gestureCancelled = true,
                pointerStillPressed = true,
            ),
        )
        assertEquals(
            false,
            com.finsure.mobile.core.designsystem.privacyHoldShouldReveal(
                longPressTimedOut = true,
                gestureCancelled = false,
                pointerStillPressed = false,
            ),
        )
        assertEquals(
            false,
            com.finsure.mobile.core.designsystem.privacyHoldShouldReveal(
                longPressTimedOut = false,
                gestureCancelled = false,
                pointerStillPressed = true,
            ),
        )
    }

    @Test
    fun insightCopyMasksFiguresOnlyWhilePrivacyIsOn() {
        assertEquals(
            "Spend is 84210 vs 60100 last month.",
            com.finsure.mobile.core.designsystem.maskInsightCopy("Spend is 84210 vs 60100 last month.", false),
        )
        assertEquals(
            "Spend is •••• vs •••• last month.",
            com.finsure.mobile.core.designsystem.maskInsightCopy("Spend is 84210 vs 60100 last month.", true),
        )
        assertEquals(
            "EMI moved from •••• to ••••.",
            com.finsure.mobile.core.designsystem.maskInsightCopy("EMI moved from 18000 to 19500.", true),
        )
        assertEquals(
            "Food is at •••• of its monthly limit.",
            com.finsure.mobile.core.designsystem.maskInsightCopy("Food is at 92% of its monthly limit.", true),
        )
    }

    @Test
    fun serverUrlCacheSnapshotIsNonBlockingAndUpdatedExplicitly() {
        val cache = com.finsure.mobile.core.network.ServerUrlCache()
        assertEquals("", cache.snapshot())
        cache.update("https://finsure.example.com")
        assertEquals("https://finsure.example.com", cache.snapshot())
        cache.update("https://other.example.com")
        assertEquals("https://other.example.com", cache.snapshot())
    }
}
