package com.finsure.mobile.core.designsystem

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal data class BottomNavMetrics(
    val horizontalPadding: Dp,
    val sideButtonSize: Dp,
    val sideIconSize: Dp,
    val sideGap: Dp,
    val capsuleHeight: Dp,
    val tabIconSize: Dp,
    val activeTabPadding: Dp,
)

/**
 * Sizes the phone dock from the available window width instead of letting the
 * tab capsule absorb the squeeze. On narrow phones the account/FAB circles and
 * outer padding shrink so five tabs keep room between their icons.
 */
internal fun bottomNavMetrics(maxWidth: Dp, isCompact: Boolean): BottomNavMetrics {
    val width = maxWidth.value
    val veryNarrow = width < 340f
    val narrow = width < 400f
    return BottomNavMetrics(
        horizontalPadding = when {
            veryNarrow -> 10.dp
            narrow -> 12.dp
            else -> 16.dp
        },
        sideButtonSize = when {
            veryNarrow -> 44.dp
            narrow -> 48.dp
            isCompact -> 52.dp
            else -> 64.dp
        },
        sideIconSize = when {
            veryNarrow -> 20.dp
            narrow -> 21.dp
            isCompact -> 22.dp
            else -> 26.dp
        },
        sideGap = if (narrow) 6.dp else 8.dp,
        capsuleHeight = if (isCompact) 56.dp else 64.dp,
        tabIconSize = when {
            veryNarrow -> 19.dp
            narrow -> 20.dp
            else -> 21.dp
        },
        activeTabPadding = when {
            veryNarrow -> 12.dp
            narrow -> 14.dp
            else -> 18.dp
        },
    )
}
