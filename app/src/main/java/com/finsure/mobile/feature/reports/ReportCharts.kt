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
    "saved", "cashflow" -> colors.gain
    "deficit" -> colors.loss
    "other-income", "other-spend" -> colors.textMuted
    else -> CategoryColors.colorFor(node.label)
}

internal fun sankeyNodeColorForTest(label: String, kind: String, colors: FinColors): Color =
    sankeyNodeColor(SankeyNodeModel(label = label, value = 0.0, kind = kind), colors)

private fun sankeyNodePath(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    side: String,
    radius: Float,
): Path {
    val x0 = x
    val x1 = x + w
    val y0 = y
    val y1 = y + h
    val r = radius.coerceAtMost(h / 2f).coerceAtLeast(0f)
    return Path().apply {
        if (h < r * 2f || side == "center") {
            moveTo(x0, y0)
            lineTo(x1, y0)
            lineTo(x1, y1)
            lineTo(x0, y1)
            close()
            return@apply
        }
        when (side) {
            "left" -> {
                moveTo(x0 + r, y0)
                lineTo(x1, y0)
                lineTo(x1, y1)
                lineTo(x0 + r, y1)
                quadraticTo(x0, y1, x0, y1 - r)
                lineTo(x0, y0 + r)
                quadraticTo(x0, y0, x0 + r, y0)
                close()
            }
            else -> {
                moveTo(x0, y0)
                lineTo(x1 - r, y0)
                quadraticTo(x1, y0, x1, y0 + r)
                lineTo(x1, y1 - r)
                quadraticTo(x1, y1, x1 - r, y1)
                lineTo(x0, y1)
                close()
            }
        }
    }
}

private fun sankeyLinkPath(x1: Float, y1: Float, x2: Float, y2: Float): Path {
    val cx = (x1 + x2) / 2f
    return Path().apply {
        moveTo(x1, y1)
        cubicTo(cx, y1, cx, y2, x2, y2)
    }
}

/**
 * Hand-drawn cash-flow Sankey in sure's visual idiom: 13dp outer-rounded bars,
 * thin 10%-opacity gradient link strokes through a green Cash Flow spine, and
 * one shared px-per-rupee scale so ribbons never flare.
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
            .height(186.dp)
            .clearAndSetSemantics {
                contentDescription = "Cash flow Sankey diagram with ${model.left.size} income sources and ${model.right.size} outflows"
            },
    ) {
        val margin = 10.dp.toPx()
        val barW = 13.dp.toPx()
        val gap = 14.dp.toPx()
        val leftX = margin
        val rightX = size.width - margin - barW
        val centerX = size.width / 2f - barW / 2f
        val usableH = (size.height - margin * 2f).coerceAtLeast(1f)
        val nodeCount = maxOf(model.left.size, model.right.size, 1)
        val totalGaps = (nodeCount - 1).coerceAtLeast(0) * gap
        val scale = ((usableH - totalGaps) / model.totalFlow.toFloat().coerceAtLeast(0.01f)).coerceAtLeast(0f)
        val centerH = (model.totalFlow.toFloat() * scale).coerceAtLeast(0f)
        val centerY = margin + (usableH - centerH) / 2f

        fun layoutSide(nodes: List<SankeyNodeModel>, x: Float): List<PositionedSankeyNode> {
            if (nodes.isEmpty()) return emptyList()
            val sideHeight = model.totalFlow.toFloat() * scale + (nodes.size - 1) * gap
            var y = margin + (usableH - sideHeight) / 2f
            return nodes.map { node ->
                val h = (node.value.toFloat() * scale).coerceAtLeast(0f)
                val placed = PositionedSankeyNode(node = node, x = x, y = y, h = h)
                y += h + gap
                placed
            }
        }

        val left = layoutSide(model.left, leftX)
        val right = layoutSide(model.right, rightX)
        val centerColor = colors.gain

        fun drawFlowLink(
            x1: Float,
            y1: Float,
            x2: Float,
            y2: Float,
            width: Float,
            startColor: Color,
            endColor: Color,
            dim: Boolean,
        ) {
            val alpha = if (dim) 0.05f else 0.1f
            drawPath(
                path = sankeyLinkPath(x1, y1, x2, y2),
                brush = Brush.horizontalGradient(
                    colors = listOf(startColor.copy(alpha = alpha), endColor.copy(alpha = alpha)),
                    startX = x1,
                    endX = x2,
                ),
                style = Stroke(width = width.coerceAtLeast(1f), cap = StrokeCap.Butt),
            )
        }

        var poolYLeft = centerY
        left.forEach { placed ->
            val base = sankeyNodeColor(placed.node, colors)
            val dim = selectedKey != null && selectedKey != placed.node.key
            drawFlowLink(
                x1 = placed.x + barW,
                y1 = placed.y + placed.h / 2f,
                x2 = centerX,
                y2 = poolYLeft + placed.h / 2f,
                width = placed.h,
                startColor = base,
                endColor = centerColor,
                dim = dim,
            )
            poolYLeft += placed.h
        }

        var poolYRight = centerY
        right.forEach { placed ->
            val base = sankeyNodeColor(placed.node, colors)
            val dim = selectedKey != null && selectedKey != placed.node.key
            drawFlowLink(
                x1 = centerX + barW,
                y1 = poolYRight + placed.h / 2f,
                x2 = placed.x,
                y2 = placed.y + placed.h / 2f,
                width = placed.h,
                startColor = centerColor,
                endColor = base,
                dim = dim,
            )
            poolYRight += placed.h
        }

        // Green central Cash Flow spine, matching the sure chart's structural node.
        drawPath(
            path = sankeyNodePath(centerX, centerY, barW, centerH.coerceAtLeast(2.dp.toPx()), "center", 0f),
            color = centerColor,
        )

        (left + right).forEach { placed ->
            val color = sankeyNodeColor(placed.node, colors)
            val dim = selectedKey != null && selectedKey != placed.node.key
            val shape = sankeyNodePath(
                placed.x,
                placed.y,
                barW,
                placed.h.coerceAtLeast(2.dp.toPx()),
                if (placed.x < size.width / 2f) "left" else "right",
                8.dp.toPx(),
            )
            drawPath(path = shape, color = color.copy(alpha = if (dim) 0.4f else 1f))
            if (selectedKey == placed.node.key) {
                drawPath(
                    path = shape,
                    color = colors.textPrimary,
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
