package com.finsure.mobile.feature.reports

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsure.mobile.core.designsystem.CategoryColors
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinColors
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.report.ReportHtml
import com.finsure.mobile.core.report.SankeyFlowModel
import com.finsure.mobile.core.report.SankeyNodeModel
import com.finsure.mobile.data.model.MonteCarloResponseDto

private data class PositionedSankeyNode(
    val node: SankeyNodeModel,
    val x: Float,
    val y: Float,
    val h: Float,
)

private fun sankeyNodeColor(node: SankeyNodeModel, colors: FinColors): Color = when (node.kind) {
    "saved" -> colors.gain
    "deficit" -> colors.warning
    "other-income", "other-spend" -> colors.textMuted
    else -> CategoryColors.colorFor(node.label)
}

internal fun sankeyNodeColorForTest(label: String, kind: String, colors: FinColors): Color =
    sankeyNodeColor(SankeyNodeModel(label = label, value = 0.0, kind = kind), colors)

private fun ribbonPath(x1: Float, y1: Float, h1: Float, x2: Float, y2: Float, h2: Float): Path {
    val cx = (x1 + x2) / 2f
    return Path().apply {
        moveTo(x1, y1)
        cubicTo(cx, y1, cx, y2, x2, y2)
        lineTo(x2, y2 + h2)
        cubicTo(cx, y2 + h2, cx, y1 + h1, x1, y1 + h1)
        close()
    }
}

/**
 * Hand-drawn cash-flow Sankey: income sources → cash pool → spending + saved.
 * Uses a single px-per-rupee scale across both sides so ribbons never flare.
 */
@Composable
internal fun SankeyFlowDiagram(
    model: SankeyFlowModel,
    selectedKey: String?,
    modifier: Modifier = Modifier,
) {
    val colors = FinTheme.colors
    if (model.isEmpty) {
        Box(modifier = modifier.fillMaxWidth().height(120.dp)) {
            Text(
                text = "No income or spending recorded for this month.",
                style = FinBodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        return
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(178.dp)
            .clearAndSetSemantics {
                contentDescription = "Cash flow Sankey diagram with ${model.left.size} income sources and ${model.right.size} outflows"
            },
    ) {
        val padX = 8.dp.toPx()
        val padY = 10.dp.toPx()
        val barW = 8.dp.toPx()
        val poolW = 8.dp.toPx()
        val gap = 12.dp.toPx()
        val leftX = padX
        val rightX = size.width - padX - barW
        val midX = size.width / 2f - poolW / 2f
        val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
        val nodeCount = maxOf(model.left.size, model.right.size, 1)
        val totalGaps = (nodeCount - 1).coerceAtLeast(0) * gap
        val scale = ((usableH - totalGaps) / model.totalFlow.toFloat().coerceAtLeast(0.01f)).coerceAtLeast(0f)
        val poolH = (model.totalFlow.toFloat() * scale).coerceAtLeast(0f)
        val poolTop = padY + (usableH - poolH) / 2f

        fun layoutSide(nodes: List<SankeyNodeModel>, x: Float): List<PositionedSankeyNode> {
            if (nodes.isEmpty()) return emptyList()
            val sideHeight = model.totalFlow.toFloat() * scale + (nodes.size - 1) * gap
            var y = padY + (usableH - sideHeight) / 2f
            return nodes.map { node ->
                val h = (node.value.toFloat() * scale).coerceAtLeast(0f)
                val placed = PositionedSankeyNode(node = node, x = x, y = y, h = h)
                y += h + gap
                placed
            }
        }

        val left = layoutSide(model.left, leftX)
        val right = layoutSide(model.right, rightX)

        var poolYLeft = poolTop
        left.forEach { placed ->
            val base = sankeyNodeColor(placed.node, colors)
            val dim = selectedKey != null && selectedKey != placed.node.key
            val alphaStart = if (dim) 0.12f else 0.42f
            val alphaEnd = if (dim) 0.06f else 0.16f
            val path = ribbonPath(placed.x + barW, placed.y, placed.h, midX, poolYLeft, placed.h)
            drawPath(
                path = path,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        base.copy(alpha = alphaStart),
                        base.copy(alpha = alphaEnd),
                    ),
                    startX = placed.x + barW,
                    endX = midX,
                ),
            )
            poolYLeft += placed.h
        }

        var poolYRight = poolTop
        right.forEach { placed ->
            val base = sankeyNodeColor(placed.node, colors)
            val dim = selectedKey != null && selectedKey != placed.node.key
            val alphaStart = if (dim) 0.12f else 0.42f
            val alphaEnd = if (dim) 0.06f else 0.16f
            val path = ribbonPath(midX + poolW, poolYRight, placed.h, placed.x, placed.y, placed.h)
            drawPath(
                path = path,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        base.copy(alpha = alphaStart),
                        base.copy(alpha = alphaEnd),
                    ),
                    startX = midX + poolW,
                    endX = placed.x,
                ),
            )
            poolYRight += placed.h
        }

        drawRoundRect(
            color = colors.textMuted.copy(alpha = 0.35f),
            topLeft = Offset(midX, poolTop),
            size = Size(poolW, poolH),
            cornerRadius = CornerRadius(poolW / 2f, poolW / 2f),
        )

        (left + right).forEach { placed ->
            val color = sankeyNodeColor(placed.node, colors)
            val dim = selectedKey != null && selectedKey != placed.node.key
            drawRoundRect(
                color = color.copy(alpha = if (dim) 0.35f else 1f),
                topLeft = Offset(placed.x, placed.y),
                size = Size(barW, placed.h.coerceAtLeast(2.dp.toPx())),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
            if (selectedKey == placed.node.key) {
                drawRoundRect(
                    color = colors.textPrimary,
                    topLeft = Offset(placed.x - 1.5.dp.toPx(), placed.y - 1.5.dp.toPx()),
                    size = Size(barW + 3.dp.toPx(), placed.h.coerceAtLeast(2.dp.toPx()) + 3.dp.toPx()),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
        }
    }
}

/** Percentile fan chart (P10–P90, P25–P75, median, FIRE target, retirement marker). */
@Composable
internal fun MonteCarloFanChart(
    response: MonteCarloResponseDto,
    isMasked: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = FinTheme.colors
    val points = remember(response) { monteCarloChartPoints(response) }
    if (points.size < 2) {
        Box(modifier = modifier.fillMaxWidth().height(140.dp)) {
            Text(
                text = "Not enough simulation points to draw a chart.",
                style = FinBodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        return
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(232.dp)
            .clearAndSetSemantics {
                contentDescription = "Projected retirement corpus percentile chart from age ${points.first().age} to ${points.last().age}"
            },
    ) {
        val leftPad = 50.dp.toPx()
        val rightPad = 8.dp.toPx()
        val topPad = 10.dp.toPx()
        val bottomPad = 22.dp.toPx()
        val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
        val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

        val maxValue = maxOf(
            points.maxOf { it.p90 },
            points.maxOf { it.target },
            1.0,
        ).toFloat() * 1.05f

        fun xAt(index: Int): Float =
            if (points.size <= 1) leftPad else leftPad + chartW * index.toFloat() / (points.size - 1)

        fun yAt(value: Double): Float {
            val ratio = (value.toFloat() / maxValue).coerceIn(0f, 1f)
            return topPad + chartH * (1f - ratio)
        }

        val yPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9.sp.toPx()
            color = colors.textMuted.toArgb()
            textAlign = Paint.Align.RIGHT
        }
        for (step in 0..3) {
            val fraction = step / 3f
            val gridY = topPad + chartH * (1f - fraction)
            drawLine(
                color = colors.borderSubtle,
                start = Offset(leftPad, gridY),
                end = Offset(size.width - rightPad, gridY),
                strokeWidth = 1.dp.toPx(),
            )
            val gridValue = maxValue * fraction
            val label = if (isMasked) ReportHtml.MASK else compactInr(gridValue.toDouble())
            drawContext.canvas.nativeCanvas.drawText(
                label,
                leftPad - 6.dp.toPx(),
                gridY + 3.dp.toPx(),
                yPaint,
            )
        }

        fun bandPath(
            lower: (MonteCarloChartPoint) -> Double,
            upper: (MonteCarloChartPoint) -> Double,
        ): Path {
            val path = Path()
            points.forEachIndexed { index, point ->
                val x = xAt(index)
                val y = yAt(upper(point))
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            for (index in points.indices.reversed()) {
                path.lineTo(xAt(index), yAt(lower(points[index])))
            }
            path.close()
            return path
        }

        drawPath(
            path = bandPath({ it.p10 }, { it.p90 }),
            color = colors.flowTransfer.copy(alpha = 0.14f),
        )
        drawPath(
            path = bandPath({ it.p25 }, { it.p75 }),
            color = colors.flowTransfer.copy(alpha = 0.22f),
        )

        val medianPath = Path()
        points.forEachIndexed { index, point ->
            val x = xAt(index)
            val y = yAt(point.p50)
            if (index == 0) medianPath.moveTo(x, y) else medianPath.lineTo(x, y)
        }
        drawPath(
            path = medianPath,
            color = colors.gain,
            style = Stroke(
                width = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )

        val targetPath = Path()
        points.forEachIndexed { index, point ->
            val x = xAt(index)
            val y = yAt(point.target)
            if (index == 0) targetPath.moveTo(x, y) else targetPath.lineTo(x, y)
        }
        drawPath(
            path = targetPath,
            color = colors.textMuted,
            style = Stroke(
                width = 1.4.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())),
            ),
        )

        val retirementIndex = points.indexOfFirst { it.phase == "retirement" }
            .takeIf { it >= 0 }
            ?: points.indexOfFirst { it.age >= response.plan.retirementAge }
        if (retirementIndex in points.indices) {
            val rx = xAt(retirementIndex)
            drawLine(
                color = colors.textMuted.copy(alpha = 0.55f),
                start = Offset(rx, topPad),
                end = Offset(rx, topPad + chartH),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
            )
        }

        val xPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9.sp.toPx()
            color = colors.textMuted.toArgb()
            textAlign = Paint.Align.CENTER
        }
        val baselineY = size.height - 5.dp.toPx()
        drawContext.canvas.nativeCanvas.drawText(points.first().age.toString(), leftPad, baselineY, xPaint)
        drawContext.canvas.nativeCanvas.drawText(points.last().age.toString(), size.width - rightPad, baselineY, xPaint)
        if (retirementIndex in points.indices) {
            val rAge = points[retirementIndex].age
            if (rAge != points.first().age && rAge != points.last().age) {
                drawContext.canvas.nativeCanvas.drawText(rAge.toString(), xAt(retirementIndex), baselineY, xPaint)
            }
        }
    }
}
