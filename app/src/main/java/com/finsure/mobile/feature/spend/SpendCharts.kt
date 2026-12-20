package com.finsure.mobile.feature.spend

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinMotion
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.LocalReducedMotion
import com.finsure.mobile.data.model.DailySpendDto
import java.time.LocalDate

@Composable
fun DailyBurnChart(
    current: List<DailySpendDto>,
    previous: List<DailySpendDto>,
    modifier: Modifier = Modifier,
) {
    val colors = FinTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val currentPoints = cumulativeByDay(current)
    val previousPoints = cumulativeByDay(previous)

    val reveal = remember(current, previous, reducedMotion) {
        Animatable(if (reducedMotion) 1f else 0f)
    }
    LaunchedEffect(current, previous, reducedMotion) {
        if (!reducedMotion && reveal.value < 1f) {
            reveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = FinMotion.ENTRANCE_MS + 160, easing = FinMotion.EnterEasing),
            )
        }
    }

    if (currentPoints.isEmpty() && previousPoints.isEmpty()) {
        Text("No daily spend recorded for this month.", style = FinBodyMedium, color = colors.textSecondary)
        return
    }

    val maxValue = listOf(
        currentPoints.lastOrNull()?.second ?: 0.0,
        previousPoints.lastOrNull()?.second ?: 0.0,
    ).maxOrNull() ?: 0.0
    val maxDay = listOf(
        currentPoints.lastOrNull()?.first ?: 1,
        previousPoints.lastOrNull()?.first ?: 1,
    ).maxOrNull() ?: 1
    val safeMax = maxValue.coerceAtLeast(1.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(FinSpacing.lg)) {
            LegendDot(color = colors.brandPrimary, label = "This month")
            LegendDot(color = colors.textMuted, label = "Last month")
        }
        Spacer(modifier = Modifier.height(FinSpacing.md))
        Canvas(modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)) {
            val topPad = 6.dp.toPx()
            val bottomPad = 6.dp.toPx()
            val usable = size.height - topPad - bottomPad
            val xFor = { day: Int -> ((day - 1).coerceIn(0, 30) / 30f) * size.width }
            val yFor = { value: Double -> topPad + usable * (1f - (value / safeMax).toFloat()).coerceIn(0f, 1f) }

            // horizontal guides
            for (i in 0..3) {
                val y = topPad + usable * (i / 3f)
                drawLine(
                    color = colors.borderSubtle,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            fun drawSeries(points: List<Pair<Int, Double>>, color: Color, dashed: Boolean) {
                if (points.size < 2) return
                val path = Path().apply {
                    points.forEachIndexed { index, (day, value) ->
                        val x = xFor(day)
                        val y = yFor(value)
                        if (index == 0) moveTo(x, y) else lineTo(x, y)
                    }
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(
                        width = (if (dashed) 1.6f else 2.2f).dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = if (dashed) {
                            PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                        } else {
                            null
                        },
                    ),
                )
                val last = points.last()
                drawCircle(
                    color = color,
                    radius = 4.dp.toPx(),
                    center = Offset(xFor(last.first), yFor(last.second)),
                )
            }

            clipRect(right = size.width * reveal.value) {
                drawSeries(previousPoints, colors.textMuted, dashed = true)
                drawSeries(currentPoints, colors.brandPrimary, dashed = false)
            }
        }
        Spacer(modifier = Modifier.height(FinSpacing.sm))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Day 1", style = FinLabelSmall, color = colors.textMuted)
            Text("Day ${((maxDay / 2).coerceAtLeast(1))}", style = FinLabelSmall, color = colors.textMuted)
            Text("Day $maxDay", style = FinLabelSmall, color = colors.textMuted)
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    val colors = FinTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Spacer(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = FinLabelSmall, color = colors.textSecondary)
    }
}

private fun cumulativeByDay(points: List<DailySpendDto>): List<Pair<Int, Double>> {
    val byDay = points
        .mapNotNull { point ->
            val day = runCatching { LocalDate.parse(point.day).dayOfMonth }.getOrNull()
                ?: point.day.takeLast(2).toIntOrNull()
                ?: return@mapNotNull null
            day to point.total
        }
        .sortedBy { it.first }
    var running = 0.0
    return byDay.map { (day, total) ->
        running += total
        day to running
    }
}
