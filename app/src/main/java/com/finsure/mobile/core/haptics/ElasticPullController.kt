package com.finsure.mobile.core.haptics

import kotlin.math.exp

enum class ReleaseOutcome {
    None,
    SnapBackOnly,
    TriggerRefresh,
}

/**
 * Pure state machine + nonlinear rubber-band resistance model for Elastic Pull-to-Refresh.
 * Decoupled from Compose/Android UI so every gesture edge case is unit-testable.
 */
class ElasticPullController(
    private val triggerPx: Float,
    private val maxPullPx: Float,
    private val engageMinPx: Float = 12f,
    private val disarmRatio: Float = 0.90f,
    private val notchCount: Int = 6,
    private val haptics: HapticEngine,
) {
    var rawPullPx: Float = 0f
        private set
    var dampenedPx: Float = 0f
        private set
    var progress: Float = 0f
        private set
    var isArmed: Boolean = false
        private set

    private var hasEngaged: Boolean = false
    private var lastNotch: Int = 0

    fun onPullDelta(deltaY: Float, isRefreshing: Boolean): Float {
        if (isRefreshing) return 0f

        val nextRaw = (rawPullPx + deltaY).coerceIn(0f, maxPullPx * 3.5f)
        rawPullPx = nextRaw

        // Nonlinear rubber-band curve: responsive at start, progressively stiffer near threshold
        val scale = triggerPx * 1.45f
        val nextDampened = if (nextRaw <= 0f) 0f else maxPullPx * (1f - exp(-nextRaw / scale))
        dampenedPx = nextDampened
        val nextProgress = (nextDampened / triggerPx).coerceAtLeast(0f)
        progress = nextProgress

        if (!hasEngaged && nextDampened >= engageMinPx) {
            hasEngaged = true
            haptics.softImpact()
        }

        val currentNotch = (nextProgress.coerceAtMost(1f) * notchCount).toInt()
        if (hasEngaged && !isArmed && currentNotch > lastNotch && nextProgress < 1f) {
            lastNotch = currentNotch
            haptics.elasticPull(nextProgress)
        }

        if (!isArmed && nextProgress >= 1f) {
            isArmed = true
            lastNotch = notchCount
            haptics.elasticThreshold()
        } else if (isArmed && nextProgress < disarmRatio) {
            isArmed = false
            lastNotch = currentNotch
            haptics.elasticDisarm()
        }

        return nextDampened
    }

    fun onRelease(isRefreshing: Boolean): ReleaseOutcome {
        if (dampenedPx <= 0f && rawPullPx <= 0f) {
            reset()
            return ReleaseOutcome.None
        }
        val shouldRefresh = isArmed && !isRefreshing
        haptics.elasticRelease(armed = shouldRefresh)
        reset()
        return if (shouldRefresh) ReleaseOutcome.TriggerRefresh else ReleaseOutcome.SnapBackOnly
    }

    fun cancel() {
        reset()
    }

    private fun reset() {
        rawPullPx = 0f
        dampenedPx = 0f
        progress = 0f
        isArmed = false
        hasEngaged = false
        lastNotch = 0
    }
}
