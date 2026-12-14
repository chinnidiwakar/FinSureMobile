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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.finsure.mobile.core.haptics.ElasticPullController
import com.finsure.mobile.core.haptics.LocalHapticEngine
import com.finsure.mobile.core.haptics.ReleaseOutcome
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Elastic rubber-band pull-to-refresh container.
 * Uses ElasticPullController for nonlinear resistance, progressive quantized tension ticks,
 * single-shot threshold detent with hysteresis disarm, spring-synchronized release snap,
 * and distinct success/error completion haptics.
 */
@Composable
fun TactilePullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    hasRefreshError: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticEngine.current
    val scope = rememberCoroutineScope()

    val triggerPx = with(density) { 88.dp.toPx() }
    val maxPullPx = with(density) { 148.dp.toPx() }
    val engageMinPx = with(density) { 6.dp.toPx() }

    val pullOffset = remember { Animatable(0f) }
    val controller = remember(haptics, triggerPx, maxPullPx) {
        ElasticPullController(
            triggerPx = triggerPx,
            maxPullPx = maxPullPx,
            engageMinPx = engageMinPx,
            haptics = haptics,
        )
    }
    var wasRefreshing by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { controller.cancel() }
    }

    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            wasRefreshing = true
            if (pullOffset.value < triggerPx * 0.42f) {
                pullOffset.animateTo(
                    targetValue = triggerPx * 0.42f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
            }
        } else {
            if (wasRefreshing) {
                wasRefreshing = false
                if (hasRefreshError) haptics.error() else haptics.success()
            }
            if (pullOffset.value > 0f) {
                pullOffset.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                )
            }
        }
    }

    val connection = remember(isRefreshing, controller) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y < 0f && pullOffset.value > 0f) {
                    val dampened = controller.onPullDelta(available.y, isRefreshing)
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
                val dampened = controller.onPullDelta(available.y, isRefreshing)
                scope.launch { pullOffset.snapTo(dampened) }
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                when (controller.onRelease(isRefreshing)) {
                    ReleaseOutcome.TriggerRefresh -> {
                        onRefresh()
                        scope.launch {
                            pullOffset.animateTo(
                                targetValue = triggerPx * 0.42f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            )
                        }
                    }
                    ReleaseOutcome.SnapBackOnly -> {
                        scope.launch {
                            pullOffset.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            )
                        }
                    }
                    ReleaseOutcome.None -> Unit
                }
                return Velocity.Zero
            }
        }
    }

    val colors = FinTheme.colors
    val progress = (pullOffset.value / triggerPx).coerceIn(0f, 1.25f)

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
                val halfWidth = (size.width * 0.36f) * activeProgress.coerceAtMost(1f)
                val centerX = size.width / 2f
                val lineColor = if (controller.isArmed || isRefreshing) {
                    colors.brandPrimary
                } else {
                    colors.textSecondary
                }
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
