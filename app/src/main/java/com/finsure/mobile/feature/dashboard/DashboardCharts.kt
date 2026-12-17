package com.finsure.mobile.feature.dashboard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.finsure.mobile.core.haptics.LocalHapticEngine
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinMotion
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.LocalReducedMotion
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.data.model.NetWorthPointDto
import kotlin.math.roundToInt

@Composable
fun NetWorthSparkline(
    points: List<NetWorthPointDto>,
    useGross: Boolean,
    isPositive: Boolean,
    isMasked: Boolean,
    onScrubPoint: (NetWorthPointDto?) -> Unit,
    modifier: Modifier = Modifier,
    strokeColorOverride: Color? = null,
) {
    val colors = FinTheme.colors
    val haptics = LocalHapticEngine.current
    val reducedMotion = LocalReducedMotion.current
    val strokeColor = strokeColorOverride ?: if (isPositive) colors.gain else colors.loss

    var activeIndex by remember(points) { mutableStateOf<Int?>(null) }
    val revealProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion && revealProgress.value < 1f) {
            revealProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = FinMotion.ENTRANCE_MS + 140, easing = FinMotion.EnterEasing),
            )
        }
    }

    if (points.size < 2) {
        Box(modifier = modifier.height(68.dp))
        return
    }

    val values = remember(points, useGross) {
        points.map { if (useGross) it.netWorth else (it.netWorthOwn ?: it.netWorth) }
    }
    val minVal = values.minOrNull() ?: 0.0
    val maxVal = values.maxOrNull() ?: 0.0
    val range = (maxVal - minVal).takeIf { it > 0.01 } ?: 1.0

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(84.dp)
            .pointerInput(points) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val idx = ((offset.x / size.width) * (points.size - 1))
                            .roundToInt()
                            .coerceIn(0, points.lastIndex)
                        activeIndex = idx
                        haptics.lightTap()
                        onScrubPoint(points[idx])
                    },
                    onDrag = { change, _ ->
                        val idx = ((change.position.x / size.width) * (points.size - 1))
                            .roundToInt()
                            .coerceIn(0, points.lastIndex)
                        if (idx != activeIndex) {
                            activeIndex = idx
                            haptics.selection()
                            onScrubPoint(points[idx])
                        }
                    },
                    onDragEnd = {
                        activeIndex = null
                        haptics.magneticSnap()
                        onScrubPoint(null)
                    },
                    onDragCancel = {
                        activeIndex = null
                        onScrubPoint(null)
                    },
                )
            },
    ) {
        val topPad = 8.dp.toPx()
        val bottomPad = 8.dp.toPx()
        val usableHeight = size.height - topPad - bottomPad
        val stepX = size.width / (values.size - 1).coerceAtLeast(1)

        val coords = values.mapIndexed { i, v ->
            val x = i * stepX
            val normalized = ((v - minVal) / range).toFloat()
            val y = topPad + usableHeight * (1f - normalized)
            Offset(x, y)
        }

        val linePath = Path().apply {
            coords.forEachIndexed { idx, pt ->
                if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(coords.last().x, size.height)
            lineTo(coords.first().x, size.height)
            close()
        }

        clipRect(right = size.width * revealProgress.value) {
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        strokeColor.copy(alpha = if (isMasked) 0.06f else 0.26f),
                        strokeColor.copy(alpha = 0.02f),
                    ),
                ),
            )
            drawPath(
                path = linePath,
                color = if (isMasked) colors.textMuted else strokeColor,
                style = Stroke(
                    width = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }

        revealProgress.value.let { reveal ->
            if (reveal > 0.02f && reveal < 0.995f) {
                // Soft head dot riding the reveal edge, fading out as the line completes.
                val f = reveal * (coords.size - 1)
                val i0 = f.toInt().coerceIn(0, coords.lastIndex)
                val i1 = (i0 + 1).coerceAtMost(coords.lastIndex)
                val t = f - i0
                val head = Offset(
                    x = coords[i0].x + (coords[i1].x - coords[i0].x) * t,
                    y = coords[i0].y + (coords[i1].y - coords[i0].y) * t,
                )
                drawCircle(
                    color = strokeColor.copy(alpha = 0.30f * (1f - reveal)),
                    radius = 6.dp.toPx(),
                    center = head,
                )
            }
        }

        activeIndex?.let { idx ->
            val pt = coords.getOrNull(idx) ?: return@let
            drawLine(
                color = colors.borderSubtle,
                start = Offset(pt.x, 0f),
                end = Offset(pt.x, size.height),
                strokeWidth = 1.dp.toPx(),
            )
            drawCircle(
                color = strokeColor,
                radius = 5.dp.toPx(),
                center = pt,
            )
        }
    }
}

@Composable
fun ProportionalSplitBar(
    segments: List<Pair<Color, Double>>,
    modifier: Modifier = Modifier,
    minSegmentShare: Float = 0.02f,
) {
    val colors = FinTheme.colors
    val total = segments.sumOf { it.second.coerceAtLeast(0.0) }
    if (total <= 0.0) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(colors.surfaceSecondary),
        )
        return
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(999.dp)),
    ) {
        segments.filter { it.second > 0.0 }.forEach { (color, value) ->
            val weight = (value / total).toFloat().coerceAtLeast(minSegmentShare)
            Box(
                modifier = Modifier
                    .weight(weight)
                    .fillMaxHeight()
                    .background(color),
            )
        }
    }
}

@Composable
fun MonthlyCashFlowBar(
    income: Double,
    spend: Double,
    isMasked: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = FinTheme.colors
    val ratio = if (income > 0.0) (spend / income).toFloat().coerceIn(0f, 1f) else 0f
    val barColor = when {
        income > 0.0 && spend > income -> colors.loss
        income > 0.0 && spend > income * 0.85 -> colors.warning
        else -> colors.brandPrimary
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Text("SPENT THIS MONTH", style = FinLabelSmall, color = colors.textMuted)
                Text(
                    text = if (isMasked) "\u20B9\u2022\u2022\u2022\u2022\u2022" else CurrencyFormatter.formatInr(spend),
                    style = FinBodyMedium,
                    color = colors.textPrimary,
                )
            }
            Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                Text("INCOME", style = FinLabelSmall, color = colors.textMuted)
                Text(
                    text = if (isMasked) "\u20B9\u2022\u2022\u2022\u2022\u2022" else CurrencyFormatter.formatInr(income),
                    style = FinBodyMedium,
                    color = colors.gain,
                )
            }
        }
        Spacer(modifier = Modifier.height(FinSpacing.sm))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(colors.surfaceSecondary),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor),
            )
        }
    }
}
