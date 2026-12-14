package com.finsure.mobile

import com.finsure.mobile.core.haptics.ElasticPullController
import com.finsure.mobile.core.haptics.HapticEngine
import com.finsure.mobile.core.haptics.NoOpHapticEngine
import com.finsure.mobile.core.haptics.ReleaseOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class RecordingHapticEngine : HapticEngine {
    override val isEnabled: Boolean = true
    val events = mutableListOf<String>()

    override fun lightTap() { events += "lightTap" }
    override fun mediumTap() { events += "mediumTap" }
    override fun heavyImpact() { events += "heavyImpact" }
    override fun softImpact() { events += "softImpact" }
    override fun selection() { events += "selection" }
    override fun success() { events += "success" }
    override fun warning() { events += "warning" }
    override fun error() { events += "error" }
    override fun elasticPull(progress: Float) { events += "elasticPull" }
    override fun elasticThreshold() { events += "elasticThreshold" }
    override fun elasticDisarm() { events += "elasticDisarm" }
    override fun elasticRelease(armed: Boolean) { events += "elasticRelease($armed)" }
    override fun magneticSnap() { events += "magneticSnap" }
    override fun transactionConfirmed() { events += "transactionConfirmed" }
    override fun secureUnlock() { events += "secureUnlock" }
    override fun navigationSelection() { events += "navigationSelection" }
    override fun toggle(enabled: Boolean) { events += "toggle($enabled)" }
}

class ElasticPullControllerTest {

    private fun newController(haptics: HapticEngine = RecordingHapticEngine()) =
        ElasticPullController(
            triggerPx = 100f,
            maxPullPx = 160f,
            engageMinPx = 10f,
            disarmRatio = 0.90f,
            notchCount = 6,
            haptics = haptics,
        )

    @Test
    fun pullBelowThresholdEngagesAndSnapsBackWithoutRefreshing() {
        val haptics = RecordingHapticEngine()
        val controller = newController(haptics)

        controller.onPullDelta(40f, isRefreshing = false)
        assertFalse(controller.isArmed)
        assertTrue(haptics.events.contains("softImpact"))
        assertFalse(haptics.events.contains("elasticThreshold"))

        val outcome = controller.onRelease(isRefreshing = false)
        assertEquals(ReleaseOutcome.SnapBackOnly, outcome)
        assertEquals("elasticRelease(false)", haptics.events.last())
    }

    @Test
    fun pullToAndBeyondThresholdArmsOnceAndTriggersRefreshOnRelease() {
        val haptics = RecordingHapticEngine()
        val controller = newController(haptics)

        repeat(12) { controller.onPullDelta(30f, isRefreshing = false) }
        assertTrue(controller.isArmed)
        assertEquals(1, haptics.events.count { it == "elasticThreshold" })

        val outcome = controller.onRelease(isRefreshing = false)
        assertEquals(ReleaseOutcome.TriggerRefresh, outcome)
        assertEquals("elasticRelease(true)", haptics.events.last())
    }

    @Test
    fun crossingThresholdBackAndForthRespectsHysteresis() {
        val haptics = RecordingHapticEngine()
        val controller = newController(haptics)

        // Arm
        repeat(8) { controller.onPullDelta(30f, isRefreshing = false) }
        assertTrue(controller.isArmed)
        assertEquals(1, haptics.events.count { it == "elasticThreshold" })

        // Pull back below 0.90f -> disarm
        controller.onPullDelta(-140f, isRefreshing = false)
        assertFalse(controller.isArmed)
        assertEquals(1, haptics.events.count { it == "elasticDisarm" })

        // Re-arm
        controller.onPullDelta(160f, isRefreshing = false)
        assertTrue(controller.isArmed)
        assertEquals(2, haptics.events.count { it == "elasticThreshold" })
    }

    @Test
    fun cancelledGestureResetsStateWithoutTriggeringRelease() {
        val haptics = RecordingHapticEngine()
        val controller = newController(haptics)

        controller.onPullDelta(200f, isRefreshing = false)
        controller.cancel()
        assertFalse(controller.isArmed)
        assertEquals(0f, controller.dampenedPx, 0.01f)
        assertEquals(ReleaseOutcome.None, controller.onRelease(isRefreshing = false))
    }

    @Test
    fun ignoresPullWhenRefreshAlreadyInProgress() {
        val haptics = RecordingHapticEngine()
        val controller = newController(haptics)

        val offset = controller.onPullDelta(150f, isRefreshing = true)
        assertEquals(0f, offset, 0.01f)
        assertTrue(haptics.events.isEmpty())
    }

    @Test
    fun rapidRepeatedCyclesResetCleanly() {
        val haptics = RecordingHapticEngine()
        val controller = newController(haptics)

        repeat(3) {
            repeat(8) { controller.onPullDelta(35f, isRefreshing = false) }
            assertEquals(ReleaseOutcome.TriggerRefresh, controller.onRelease(isRefreshing = false))
            assertFalse(controller.isArmed)
        }
        assertEquals(3, haptics.events.count { it == "elasticThreshold" })
    }

    @Test
    fun noOpEngineReportsDisabled() {
        assertFalse(NoOpHapticEngine.isEnabled)
        val controller = newController(NoOpHapticEngine)
        controller.onPullDelta(200f, isRefreshing = false)
        assertEquals(ReleaseOutcome.TriggerRefresh, controller.onRelease(isRefreshing = false))
    }
}
