package com.finsure.mobile.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Tensioned-string pull-to-refresh container.
 * Fires subtle progressive haptic ticks as tension builds and a crisp snap-back
 * impulse when crossing threshold or releasing.
 */
@Composable
fun TactilePullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val triggerPx = with(density) { 88.dp.toPx() }
    val maxPullPx = with(density) { 140.dp.toPx() }
    val tickStepPx = with(density) { 18.dp.toPx() }

    val pullOffset = remember { Animatable(0f) }
    var rawPull by remember { mutableFloatStateOf(0f) }
    var lastTickBucket by remember { mutableIntStateOf(0) }
    var thresholdReached by remember { mutableStateOf(false) }

    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            if (pullOffset.value < triggerPx * 0.42f) {
                pullOffset.animateTo(
                    targetValue = triggerPx * 0.42f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
            }
        } else if (pullOffset.value > 0f) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            pullOffset.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    val connection = remember(isRefreshing) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y < 0f && pullOffset.value > 0f) {
                    val newRaw = (rawPull + available.y).coerceAtLeast(0f)
                    rawPull = newRaw
                    val dampened = min(maxPullPx, newRaw * 0.52f)
                    scope.launch { pullOffset.snapTo(dampened) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (isRefreshing || source != NestedScrollSource.UserInput || available.y <= 0f) {
                    return Offset.Zero
                }
                val newRaw = (rawPull + available.y).coerceAtMost(maxPullPx * 2.2f)
                rawPull = newRaw
                val dampened = min(maxPullPx, newRaw * 0.52f)
                scope.launch { pullOffset.snapTo(dampened) }

                val bucket = (dampened / tickStepPx).toInt()
                if (bucket > lastTickBucket && dampened < triggerPx) {
                    lastTickBucket = bucket
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                if (dampened >= triggerPx && !thresholdReached) {
                    thresholdReached = true
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullOffset.value > 0f) {
                    val shouldRefresh = thresholdReached && !isRefreshing
                    // Snap back like a released string
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    rawPull = 0f
                    lastTickBucket = 0
                    thresholdReached = false
                    if (shouldRefresh) {
                        onRefresh()
                    }
                    scope.launch {
                        pullOffset.animateTo(
                            targetValue = if (shouldRefresh) triggerPx * 0.42f else 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        )
                    }
                }
                return Velocity.Zero
            }
        }
    }

    val colors = FinTheme.colors
    val progress = (pullOffset.value / triggerPx).coerceIn(0f, 1.2f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(connection),
    ) {
        if (pullOffset.value > 2f || isRefreshing) {
            val activeProgress = if (isRefreshing) 1f else progress
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .align(Alignment.TopCenter),
            ) {
                val halfWidth = (size.width * 0.35f) * activeProgress.coerceAtMost(1f)
                val centerX = size.width / 2f
                val lineColor = if (thresholdReached || isRefreshing) colors.brandPrimary else colors.textSecondary
                drawLine(
                    color = lineColor,
                    start = Offset(centerX - halfWidth, size.height / 2f),
                    end = Offset(centerX + halfWidth, size.height / 2f),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(0, pullOffset.value.roundToInt()) },
            content = content,
        )
    }
}
