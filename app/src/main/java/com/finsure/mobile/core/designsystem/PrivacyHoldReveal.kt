package com.finsure.mobile.core.designsystem

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import com.finsure.mobile.core.haptics.LocalHapticEngine
import kotlinx.coroutines.delay

internal const val PRIVACY_REVEAL_MS = 30_000L

internal fun privacyEffectivelyMasked(privacyOn: Boolean, revealed: Boolean): Boolean =
    privacyOn && !revealed

/** Turning privacy off always drops a held reveal so turning it back on remasks. */
internal fun privacyRevealedAfterPrivacyChange(privacyOn: Boolean, revealed: Boolean): Boolean =
    privacyOn && revealed

internal fun privacyRevealTimedOut(elapsedMs: Long, revealMs: Long = PRIVACY_REVEAL_MS): Boolean =
    elapsedMs >= revealMs

/**
 * A hold reveals only after a real long-press timeout while the pointer is still down.
 * Cancellation (scroll / parent consume) must not count as a hold.
 */
internal fun privacyHoldShouldReveal(
    longPressTimedOut: Boolean,
    gestureCancelled: Boolean,
    pointerStillPressed: Boolean,
): Boolean = longPressTimedOut && !gestureCancelled && pointerStillPressed

internal class PrivacyHoldReveal(
    val effectivelyMasked: Boolean,
    val holdModifier: Modifier,
)

@Composable
internal fun rememberPrivacyHoldReveal(privacyOn: Boolean): PrivacyHoldReveal {
    var revealed by remember { mutableStateOf(false) }
    var generation by remember { mutableIntStateOf(0) }
    val haptics = LocalHapticEngine.current

    LaunchedEffect(privacyOn) {
        revealed = privacyRevealedAfterPrivacyChange(privacyOn, revealed)
    }
    LaunchedEffect(revealed, generation, privacyOn) {
        if (revealed && privacyOn) {
            delay(PRIVACY_REVEAL_MS)
            if (privacyRevealTimedOut(PRIVACY_REVEAL_MS)) {
                revealed = false
            }
        }
    }

    val holdModifier = Modifier.pointerInput(privacyOn) {
        if (!privacyOn) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            // awaitLongPressOrCancellation returns the pressed change only after a real
            // long-press timeout. Pointer-up and cancellation (scroll) both return null,
            // so a cancelled touch is never treated as a hold. Short taps stay unconsumed.
            val longPress = awaitLongPressOrCancellation(down.id)
            if (
                privacyHoldShouldReveal(
                    longPressTimedOut = longPress != null,
                    gestureCancelled = longPress == null,
                    pointerStillPressed = longPress?.pressed == true,
                )
            ) {
                revealed = true
                generation += 1
                haptics.mediumTap()
                waitForUpOrCancellation()
            }
        }
    }

    return PrivacyHoldReveal(
        effectivelyMasked = privacyEffectivelyMasked(privacyOn, revealed),
        holdModifier = holdModifier,
    )
}
