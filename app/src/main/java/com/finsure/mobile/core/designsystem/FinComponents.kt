package com.finsure.mobile.core.designsystem

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.finsure.mobile.core.util.CurrencyFormatter

@Composable
fun FinAmountText(
    amount: Double,
    isMasked: Boolean,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = FinTheme.colors.textPrimary,
    showDecimals: Boolean = false,
    showPlusSign: Boolean = false,
) {
    val displayText = if (isMasked) {
        "\u20B9\u2022\u2022\u2022\u2022\u2022\u2022"
    } else {
        CurrencyFormatter.formatInr(
            amount = amount,
            showDecimals = showDecimals,
            showPlusSign = showPlusSign,
        )
    }
    val spokenText = if (isMasked) "Balance hidden" else displayText
    Text(
        text = displayText,
        style = style,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.semantics { contentDescription = spokenText },
    )
}

@Composable
fun DeltaPill(
    deltaAmount: Double?,
    deltaPercent: Double?,
    isMasked: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = FinTheme.colors
    val isPositive = (deltaAmount ?: deltaPercent ?: 0.0) >= 0.0
    val fg = when {
        isMasked -> colors.textSecondary
        isPositive -> colors.gain
        else -> colors.loss
    }
    val bg = when {
        isMasked -> colors.surfaceSecondary
        isPositive -> colors.gainSubtle
        else -> colors.lossSubtle
    }

    val text = buildString {
        if (isMasked) {
            append("\u2022\u2022\u2022\u2022")
        } else {
            if (deltaAmount != null) {
                append(CurrencyFormatter.formatInr(deltaAmount, showPlusSign = true))
            }
            if (deltaPercent != null) {
                if (deltaAmount != null) append(" (")
                append(CurrencyFormatter.formatPercent(deltaPercent))
                if (deltaAmount != null) append(")")
            }
        }
    }

    val spoken = if (isMasked) {
        "Change hidden"
    } else {
        val dir = if (isPositive) "Up" else "Down"
        "$dir $text"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .semantics { contentDescription = spoken },
    ) {
        if (!isMasked) {
            Icon(
                imageVector = if (isPositive) Icons.Rounded.ArrowDropUp else Icons.Rounded.ArrowDropDown,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = text,
            style = FinLabelSmall,
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
fun FinShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
) {
    val colors = FinTheme.colors
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerShift",
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            colors.surfaceSecondary,
            colors.surfaceTertiary,
            colors.surfaceSecondary,
        ),
        start = Offset(shift - 300f, 0f),
        end = Offset(shift, 200f),
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(brush),
    )
}
