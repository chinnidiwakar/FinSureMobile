package com.finsure.mobile.core.adaptive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Window-width class for FinSure's one-app-two-form-factors UI.
 *
 * Driven by the app window size (rotation, split-screen, fold/unfold, freeform
 * windowing), never the device model. Phones keep the compact shell in both
 * orientations; the tablet shell turns on only when the window is at least
 * 600dp wide AND 480dp tall, so a phone in landscape and a narrow split-screen
 * window fall back to the phone UI instead of a cramped tablet layout.
 */
enum class FinWindowClass { Compact, Medium, Expanded, Large }

@Immutable
data class FinAdaptiveLayout(
    val windowClass: FinWindowClass,
    val useTabletShell: Boolean,
    val masterDetail: Boolean,
    val columns: Int,
    val railWidth: Dp,
    val railExtended: Boolean,
    val contentMaxWidth: Dp,
    val formMaxWidth: Dp,
    val screenPadding: Dp,
    val cardPadding: Dp,
    val cardGap: Dp,
    val bottomContentPadding: Dp,
    val dialogWidth: Dp,
    val chartBarHeight: Dp,
) {
    val isCompact: Boolean get() = !useTabletShell
    val isTablet: Boolean get() = useTabletShell
    val isExpandedPlus: Boolean
        get() = useTabletShell && (windowClass == FinWindowClass.Expanded || windowClass == FinWindowClass.Large)
}

fun finWindowClassFor(widthDp: Float): FinWindowClass = when {
    widthDp < 600f -> FinWindowClass.Compact
    widthDp < 840f -> FinWindowClass.Medium
    widthDp < 1200f -> FinWindowClass.Expanded
    else -> FinWindowClass.Large
}

fun finAdaptiveLayoutFor(widthDp: Float, heightDp: Float): FinAdaptiveLayout {
    val rawClass = finWindowClassFor(widthDp)
    val tabletShell = widthDp >= 600f && heightDp >= 480f
    return when {
        !tabletShell -> FinAdaptiveLayout(
            windowClass = FinWindowClass.Compact,
            useTabletShell = false,
            masterDetail = false,
            columns = 1,
            railWidth = 0.dp,
            railExtended = false,
            contentMaxWidth = 600.dp,
            formMaxWidth = 600.dp,
            screenPadding = 16.dp,
            cardPadding = 16.dp,
            cardGap = 16.dp,
            bottomContentPadding = 112.dp,
            dialogWidth = 560.dp,
            chartBarHeight = 118.dp,
        )
        rawClass == FinWindowClass.Medium -> FinAdaptiveLayout(
            windowClass = FinWindowClass.Medium,
            useTabletShell = true,
            masterDetail = false,
            columns = 2,
            railWidth = 96.dp,
            railExtended = false,
            contentMaxWidth = 760.dp,
            formMaxWidth = 640.dp,
            screenPadding = 24.dp,
            cardPadding = 20.dp,
            cardGap = 16.dp,
            bottomContentPadding = 32.dp,
            dialogWidth = 560.dp,
            chartBarHeight = 140.dp,
        )
        rawClass == FinWindowClass.Expanded -> FinAdaptiveLayout(
            windowClass = FinWindowClass.Expanded,
            useTabletShell = true,
            masterDetail = true,
            columns = 2,
            railWidth = 96.dp,
            railExtended = false,
            contentMaxWidth = 1120.dp,
            formMaxWidth = 760.dp,
            screenPadding = 32.dp,
            cardPadding = 24.dp,
            cardGap = 20.dp,
            bottomContentPadding = 32.dp,
            dialogWidth = 600.dp,
            chartBarHeight = 156.dp,
        )
        else -> FinAdaptiveLayout(
            windowClass = FinWindowClass.Large,
            useTabletShell = true,
            masterDetail = true,
            columns = 3,
            railWidth = 216.dp,
            railExtended = true,
            contentMaxWidth = 1440.dp,
            formMaxWidth = 820.dp,
            screenPadding = 40.dp,
            cardPadding = 24.dp,
            cardGap = 24.dp,
            bottomContentPadding = 40.dp,
            dialogWidth = 640.dp,
            chartBarHeight = 168.dp,
        )
    }
}

@Composable
fun rememberFinAdaptiveLayout(): FinAdaptiveLayout {
    val config = LocalConfiguration.current
    return remember(config.screenWidthDp, config.screenHeightDp) {
        finAdaptiveLayoutFor(config.screenWidthDp.toFloat(), config.screenHeightDp.toFloat())
    }
}

val LocalFinAdaptive = staticCompositionLocalOf { finAdaptiveLayoutFor(360f, 800f) }
