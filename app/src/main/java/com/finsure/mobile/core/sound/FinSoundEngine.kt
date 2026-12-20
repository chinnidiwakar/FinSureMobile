package com.finsure.mobile.core.sound

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Centralized, optional semantic audio engine parallel to HapticEngine.
 * All methods represent subtle, restrained audio feedback for intentional interactions.
 */
interface FinSoundEngine {
    val isEnabled: Boolean

    fun navTick()
    fun selectClick()
    fun transactionConfirmed()
    fun billPaid()
    fun refreshDone()
    fun error()
}

object NoOpSoundEngine : FinSoundEngine {
    override val isEnabled: Boolean = false
    override fun navTick() = Unit
    override fun selectClick() = Unit
    override fun transactionConfirmed() = Unit
    override fun billPaid() = Unit
    override fun refreshDone() = Unit
    override fun error() = Unit
}

val LocalSoundEngine = staticCompositionLocalOf<FinSoundEngine> { NoOpSoundEngine }
