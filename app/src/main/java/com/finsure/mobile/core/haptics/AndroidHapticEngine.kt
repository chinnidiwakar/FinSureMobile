package com.finsure.mobile.core.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

/**
 * Native Android HapticEngine backed by VibrationEffect.Composition (API 30+),
 * VibrationEffect waveforms (API 26-29), and View.performHapticFeedback fallbacks.
 * Respects both OS haptic settings and in-app preferences, and throttles high-frequency
 * continuous gestures so the main thread is never blocked.
 */
class AndroidHapticEngine(
    private val context: Context,
    private val view: View,
    override val isEnabled: Boolean,
    private val intensity: HapticIntensity = HapticIntensity.BALANCED,
    private val timeProvider: () -> Long = { System.currentTimeMillis() },
) : HapticEngine {

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            mgr?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    private val hasVibrator: Boolean = vibrator?.hasVibrator() == true

    private val supportsClick = hasPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK)
    private val supportsTick = hasPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK)
    private val supportsThud = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        hasPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD)
    private val supportsLowTick = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        hasPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
    private val supportsQuickRise = hasPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE)
    private val supportsQuickFall = hasPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL)

    private var lastElasticTickMs: Long = 0L

    private fun hasPrimitive(primitiveId: Int): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        val vib = vibrator ?: return false
        return runCatching { vib.areAllPrimitivesSupported(primitiveId) }.getOrDefault(false)
    }

    private fun canVibrate(): Boolean {
        if (!isEnabled) return false
        @Suppress("DEPRECATION")
        val systemEnabled = runCatching {
            Settings.System.getInt(
                context.contentResolver,
                Settings.System.HAPTIC_FEEDBACK_ENABLED,
                1,
            ) == 1
        }.getOrDefault(true)
        return systemEnabled
    }

    private fun scale(base: Float): Float = (base * intensity.scale).coerceIn(0.15f, 1.0f)

    private fun playComposition(vararg steps: Pair<Int, Pair<Float, Int>>): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || !hasVibrator || vibrator == null) {
            return false
        }
        return runCatching {
            val builder = VibrationEffect.startComposition()
            steps.forEach { (primitive, ampAndDelay) ->
                builder.addPrimitive(primitive, scale(ampAndDelay.first), ampAndDelay.second)
            }
            vibrateEffect(builder.compose())
            true
        }.getOrDefault(false)
    }

    private fun playWaveform(timings: LongArray, amplitudes: IntArray): Boolean {
        if (!hasVibrator || vibrator == null) return false
        return runCatching {
            val scaledAmps = amplitudes.map { amp ->
                if (amp == 0) 0 else (amp * intensity.scale).toInt().coerceIn(20, 255)
            }.toIntArray()
            vibrateEffect(VibrationEffect.createWaveform(timings, scaledAmps, -1))
            true
        }.getOrDefault(false)
    }

    private fun vibrateEffect(effect: VibrationEffect) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val attrs = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_TOUCH)
                .build()
            vibrator?.vibrate(effect, attrs)
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(effect)
        }
    }

    private fun viewFallback(constant: Int) {
        runCatching {
            view.performHapticFeedback(
                constant,
                HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING,
            )
        }
    }

    override fun lightTap() {
        if (!canVibrate()) return
        if (supportsTick && playComposition(VibrationEffect.Composition.PRIMITIVE_TICK to (0.45f to 0))) return
        viewFallback(HapticFeedbackConstants.CLOCK_TICK)
    }

    override fun mediumTap() {
        if (!canVibrate()) return
        if (supportsClick && playComposition(VibrationEffect.Composition.PRIMITIVE_CLICK to (0.68f to 0))) return
        viewFallback(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    override fun heavyImpact() {
        if (!canVibrate()) return
        if (supportsThud && playComposition(VibrationEffect.Composition.PRIMITIVE_THUD to (0.88f to 0))) return
        if (supportsClick && playComposition(VibrationEffect.Composition.PRIMITIVE_CLICK to (0.95f to 0))) return
        viewFallback(HapticFeedbackConstants.LONG_PRESS)
    }

    override fun softImpact() {
        if (!canVibrate()) return
        if (supportsLowTick && playComposition(VibrationEffect.Composition.PRIMITIVE_LOW_TICK to (0.55f to 0))) return
        if (supportsQuickRise && playComposition(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE to (0.38f to 0))) return
        viewFallback(HapticFeedbackConstants.CLOCK_TICK)
    }

    override fun selection() {
        if (!canVibrate()) return
        if (supportsTick && playComposition(VibrationEffect.Composition.PRIMITIVE_TICK to (0.42f to 0))) return
        viewFallback(HapticFeedbackConstants.CLOCK_TICK)
    }

    override fun navigationSelection() {
        if (!canVibrate()) return
        if (supportsClick && playComposition(VibrationEffect.Composition.PRIMITIVE_CLICK to (0.52f to 0))) return
        viewFallback(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    override fun toggle(enabled: Boolean) {
        if (!canVibrate()) return
        if (enabled && supportsTick && supportsClick) {
            if (playComposition(
                    VibrationEffect.Composition.PRIMITIVE_TICK to (0.40f to 0),
                    VibrationEffect.Composition.PRIMITIVE_CLICK to (0.72f to 22),
                )
            ) return
        } else if (!enabled && supportsClick && supportsTick) {
            if (playComposition(
                    VibrationEffect.Composition.PRIMITIVE_CLICK to (0.55f to 0),
                    VibrationEffect.Composition.PRIMITIVE_TICK to (0.35f to 20),
                )
            ) return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            viewFallback(if (enabled) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF)
        } else {
            viewFallback(HapticFeedbackConstants.CONTEXT_CLICK)
        }
    }

    override fun elasticPull(progress: Float) {
        if (!canVibrate()) return
        val now = timeProvider()
        if (now - lastElasticTickMs < 34L) return
        lastElasticTickMs = now

        val clamped = progress.coerceIn(0.05f, 1.0f)
        val amp = 0.22f + (clamped * 0.50f)
        val primitive = if (supportsLowTick && clamped < 0.45f) {
            VibrationEffect.Composition.PRIMITIVE_LOW_TICK
        } else {
            VibrationEffect.Composition.PRIMITIVE_TICK
        }
        if (supportsTick && playComposition(primitive to (amp to 0))) return
        if (playWaveform(longArrayOf(0, 8), intArrayOf(0, (amp * 140).toInt()))) return
        viewFallback(HapticFeedbackConstants.CLOCK_TICK)
    }

    override fun elasticThreshold() {
        if (!canVibrate()) return
        if (supportsClick && supportsThud) {
            if (playComposition(
                    VibrationEffect.Composition.PRIMITIVE_CLICK to (0.92f to 0),
                    VibrationEffect.Composition.PRIMITIVE_THUD to (0.42f to 18),
                )
            ) return
        }
        if (supportsClick && playComposition(VibrationEffect.Composition.PRIMITIVE_CLICK to (0.95f to 0))) return
        if (playWaveform(longArrayOf(0, 14, 16, 10), intArrayOf(0, 210, 0, 100))) return
        viewFallback(HapticFeedbackConstants.LONG_PRESS)
    }

    override fun elasticDisarm() {
        if (!canVibrate()) return
        if (supportsLowTick && playComposition(VibrationEffect.Composition.PRIMITIVE_LOW_TICK to (0.45f to 0))) return
        if (supportsTick && playComposition(VibrationEffect.Composition.PRIMITIVE_TICK to (0.32f to 0))) return
        viewFallback(HapticFeedbackConstants.CLOCK_TICK)
    }

    override fun elasticRelease(armed: Boolean) {
        if (!canVibrate()) return
        if (armed) {
            if (supportsQuickFall && supportsLowTick) {
                if (playComposition(
                        VibrationEffect.Composition.PRIMITIVE_QUICK_FALL to (0.72f to 0),
                        VibrationEffect.Composition.PRIMITIVE_LOW_TICK to (0.35f to 36),
                    )
                ) return
            }
            if (supportsClick && playComposition(VibrationEffect.Composition.PRIMITIVE_CLICK to (0.78f to 0))) return
            if (playWaveform(longArrayOf(0, 16, 24, 8), intArrayOf(0, 185, 0, 75))) return
            viewFallback(HapticFeedbackConstants.CONTEXT_CLICK)
        } else {
            if (supportsQuickFall && playComposition(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL to (0.35f to 0))) return
            if (supportsTick && playComposition(VibrationEffect.Composition.PRIMITIVE_TICK to (0.30f to 0))) return
            viewFallback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    override fun magneticSnap() {
        if (!canVibrate()) return
        if (supportsClick && playComposition(VibrationEffect.Composition.PRIMITIVE_CLICK to (0.60f to 0))) return
        viewFallback(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    override fun success() {
        if (!canVibrate()) return
        if (supportsTick && supportsClick) {
            if (playComposition(
                    VibrationEffect.Composition.PRIMITIVE_TICK to (0.52f to 0),
                    VibrationEffect.Composition.PRIMITIVE_CLICK to (0.90f to 48),
                )
            ) return
        }
        if (playWaveform(longArrayOf(0, 12, 42, 18), intArrayOf(0, 130, 0, 220))) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            viewFallback(HapticFeedbackConstants.CONFIRM)
        } else {
            viewFallback(HapticFeedbackConstants.CONTEXT_CLICK)
        }
    }

    override fun transactionConfirmed() {
        if (!canVibrate()) return
        if (supportsQuickRise && supportsClick && supportsLowTick) {
            if (playComposition(
                    VibrationEffect.Composition.PRIMITIVE_QUICK_RISE to (0.50f to 0),
                    VibrationEffect.Composition.PRIMITIVE_CLICK to (0.95f to 38),
                    VibrationEffect.Composition.PRIMITIVE_LOW_TICK to (0.35f to 45),
                )
            ) return
        }
        success()
    }

    override fun secureUnlock() {
        if (!canVibrate()) return
        if (supportsClick && supportsQuickRise) {
            if (playComposition(
                    VibrationEffect.Composition.PRIMITIVE_CLICK to (0.72f to 0),
                    VibrationEffect.Composition.PRIMITIVE_QUICK_RISE to (0.48f to 30),
                )
            ) return
        }
        success()
    }

    override fun warning() {
        if (!canVibrate()) return
        if (supportsThud) {
            if (playComposition(
                    VibrationEffect.Composition.PRIMITIVE_THUD to (0.55f to 0),
                    VibrationEffect.Composition.PRIMITIVE_THUD to (0.45f to 65),
                )
            ) return
        }
        if (playWaveform(longArrayOf(0, 16, 55, 16), intArrayOf(0, 150, 0, 120))) return
        viewFallback(HapticFeedbackConstants.LONG_PRESS)
    }

    override fun error() {
        if (!canVibrate()) return
        if (supportsThud) {
            if (playComposition(
                    VibrationEffect.Composition.PRIMITIVE_THUD to (0.78f to 0),
                    VibrationEffect.Composition.PRIMITIVE_THUD to (0.92f to 62),
                )
            ) return
        }
        if (playWaveform(longArrayOf(0, 20, 50, 26), intArrayOf(0, 190, 0, 235))) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            viewFallback(HapticFeedbackConstants.REJECT)
        } else {
            viewFallback(HapticFeedbackConstants.LONG_PRESS)
        }
    }
}

@Composable
fun rememberHapticEngine(
    enabled: Boolean = true,
    intensity: HapticIntensity = HapticIntensity.BALANCED,
): HapticEngine {
    val context = LocalContext.current
    val view = LocalView.current
    return remember(context, view, enabled, intensity) {
        if (!enabled) {
            NoOpHapticEngine
        } else {
            AndroidHapticEngine(
                context = context.applicationContext,
                view = view,
                isEnabled = true,
                intensity = intensity,
            )
        }
    }
}
