package com.finsure.mobile.core.haptics

import androidx.compose.runtime.staticCompositionLocalOf

enum class HapticIntensity(val label: String, val scale: Float) {
    SUBTLE("Subtle", 0.65f),
    BALANCED("Balanced", 1.0f),
    EXPRESSIVE("Expressive", 1.25f),
}

/**
 * Centralized, platform-agnostic semantic haptic engine.
 * All methods represent meaningful physical or financial interactions
 * rather than arbitrary vibration durations.
 */
interface HapticEngine {
    val isEnabled: Boolean

    fun lightTap()
    fun mediumTap()
    fun heavyImpact()
    fun softImpact()
    fun selection()
    fun success()
    fun warning()
    fun error()
    fun elasticPull(progress: Float)
    fun elasticThreshold()
    fun elasticDisarm()
    fun elasticRelease(armed: Boolean)
    fun magneticSnap()
    fun transactionConfirmed()
    fun secureUnlock()
    fun navigationSelection()
    fun toggle(enabled: Boolean)
}

object NoOpHapticEngine : HapticEngine {
    override val isEnabled: Boolean = false
    override fun lightTap() = Unit
    override fun mediumTap() = Unit
    override fun heavyImpact() = Unit
    override fun softImpact() = Unit
    override fun selection() = Unit
    override fun success() = Unit
    override fun warning() = Unit
    override fun error() = Unit
    override fun elasticPull(progress: Float) = Unit
    override fun elasticThreshold() = Unit
    override fun elasticDisarm() = Unit
    override fun elasticRelease(armed: Boolean) = Unit
    override fun magneticSnap() = Unit
    override fun transactionConfirmed() = Unit
    override fun secureUnlock() = Unit
    override fun navigationSelection() = Unit
    override fun toggle(enabled: Boolean) = Unit
}

val LocalHapticEngine = staticCompositionLocalOf<HapticEngine> { NoOpHapticEngine }
