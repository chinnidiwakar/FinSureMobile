package com.finsure.mobile.core.adaptive

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo

enum class FinPosture { Flat, Tabletop, Book, HalfOpened }

@Immutable
data class FinHingeState(
    val isSeparating: Boolean = false,
    val isVertical: Boolean = false,
    val posture: FinPosture = FinPosture.Flat,
    val widthDp: Int = 0,
    val heightDp: Int = 0,
)

/** Pure classification so fold postures can be unit-tested without a device. */
fun classifyFinHinge(
    isSeparating: Boolean,
    isVertical: Boolean,
    isHalfOpened: Boolean,
): FinHingeState {
    if (!isSeparating) return FinHingeState()
    val posture = when {
        isHalfOpened && isVertical -> FinPosture.Book
        isHalfOpened && !isVertical -> FinPosture.Tabletop
        else -> FinPosture.HalfOpened
    }
    return FinHingeState(isSeparating = true, isVertical = isVertical, posture = posture)
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

@Composable
fun rememberFinHingeState(): FinHingeState {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() } ?: return FinHingeState()
    val density = LocalDensity.current
    val layoutInfo: WindowLayoutInfo by WindowInfoTracker.getOrCreate(context)
        .windowLayoutInfo(activity)
        .collectAsStateWithLifecycle(initialValue = WindowLayoutInfo(emptyList()))
    return remember(layoutInfo, density) {
        val features = layoutInfo.displayFeatures.filterIsInstance<FoldingFeature>()
        val feature = features.firstOrNull { it.isSeparating } ?: features.firstOrNull()
            ?: return@remember FinHingeState()
        val base = classifyFinHinge(
            isSeparating = feature.isSeparating,
            isVertical = feature.orientation == FoldingFeature.Orientation.VERTICAL,
            isHalfOpened = feature.state == FoldingFeature.State.HALF_OPENED,
        )
        base.copy(
            widthDp = with(density) { feature.bounds.width().toDp().value.toInt() }.coerceAtLeast(0),
            heightDp = with(density) { feature.bounds.height().toDp().value.toInt() }.coerceAtLeast(0),
        )
    }
}

val LocalFinHinge = staticCompositionLocalOf { FinHingeState() }
