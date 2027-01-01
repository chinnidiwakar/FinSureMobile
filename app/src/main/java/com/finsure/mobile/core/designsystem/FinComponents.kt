package com.finsure.mobile.core.designsystem

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.finsure.mobile.core.util.CurrencyFormatter

/**
 * Applies a smooth pro blur over sensitive numbers without changing layout bounds,
 * preventing any UI shifting when toggling privacy mode.
 */
fun Modifier.privacyBlur(
    isMasked: Boolean,
    blurRadius: Dp = 10.dp,
): Modifier = composed {
    val hold = rememberPrivacyHoldReveal(isMasked)
    privacyBlurVisual(hold.effectivelyMasked, blurRadius).then(hold.holdModifier)
}

private fun Modifier.privacyBlurVisual(
    isMasked: Boolean,
    blurRadius: Dp,
): Modifier = composed {
    // Masking ON takes effect in the same composition frame — never animated in —
    // so a screen switch cannot expose the real figure even briefly. Only turning
    // the mask OFF (revealing) animates back to clear.
    val revealRadius = remember {
        Animatable(
            initialValue = if (isMasked) blurRadius else 0.dp,
            typeConverter = Dp.VectorConverter,
        )
    }
    LaunchedEffect(isMasked) {
        if (isMasked) {
            revealRadius.snapTo(blurRadius)
        } else {
            revealRadius.animateTo(
                targetValue = 0.dp,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium),
            )
        }
    }
    val radius = if (isMasked) blurRadius else revealRadius.value
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (radius > 0.2.dp) {
            this.blur(radius = radius, edgeTreatment = BlurredEdgeTreatment.Unbounded)
        } else {
            this
        }
    } else {
        val fallbackAlpha = if (isMasked) 0.92f else 0f
        val maskColor = FinTheme.colors.surfaceTertiary
        this.drawWithContent {
            drawContent()
            if (fallbackAlpha > 0f) {
                drawRoundRect(
                    color = maskColor.copy(alpha = fallbackAlpha),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
            }
        }
    }
}

/**
 * Blurs text when masked and replaces its semantics with [spokenWhenMasked] so
 * TalkBack can never read the real figure aloud.
 */
fun Modifier.privacyMaskText(
    isMasked: Boolean,
    spokenWhenMasked: String = "Value hidden",
    blurRadius: Dp = 6.dp,
): Modifier = composed {
    val hold = rememberPrivacyHoldReveal(isMasked)
    this
        .privacyBlurVisual(hold.effectivelyMasked, blurRadius)
        .then(hold.holdModifier)
        .then(
            if (hold.effectivelyMasked) {
                Modifier.clearAndSetSemantics { contentDescription = spokenWhenMasked }
            } else {
                Modifier
            },
        )
}

@Composable
fun FinAmountText(
    amount: Double,
    isMasked: Boolean,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = FinTheme.colors.textPrimary,
    showDecimals: Boolean = false,
    showPlusSign: Boolean = false,
    /** Foreign value from a card alert; when set and [fxInrAmount] is null the
     *  INR is not known yet and the foreign value is shown instead. */
    fxCurrency: String? = null,
    fxAmount: Double? = null,
    fxInrAmount: Double? = null,
) {
    val foreign = fxCurrency != null && fxAmount != null
    val settled = fxInrAmount != null
    val fxText = if (foreign) CurrencyFormatter.formatFx(fxAmount, fxCurrency) else null
    val displayText = when {
        foreign && !settled -> fxText!!
        else -> CurrencyFormatter.formatInr(
            amount = amount,
            showDecimals = showDecimals,
            showPlusSign = showPlusSign,
        )
    }
    val hold = rememberPrivacyHoldReveal(isMasked)
    val spokenText = if (hold.effectivelyMasked) "Balance hidden" else displayText
    Column(modifier = modifier, horizontalAlignment = Alignment.End) {
        Text(
            text = displayText,
            style = style,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .privacyBlurVisual(hold.effectivelyMasked, 10.dp)
                .then(hold.holdModifier)
                // When masked the visible text is still the real figure: replace semantics entirely
                // so TalkBack never reads the balance aloud. Otherwise leave the text as-is.
                .then(if (hold.effectivelyMasked) Modifier.clearAndSetSemantics { contentDescription = spokenText } else Modifier),
        )
        if (foreign && settled) {
            val secondaryText = CurrencyFormatter.formatFxSecondary(fxText.orEmpty(), fxCurrency.orEmpty())
            Text(
                text = secondaryText,
                style = FinLabelSmall,
                color = FinTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.privacyMaskText(isMasked, spokenWhenMasked = "Balance hidden"),
            )
        }
    }
}

/**
 * Living financial amount that smoothly interpolates toward real backend values
 * on mount or when data changes, without ever continuously animating static values.
 * Respects [LocalReducedMotion] and [privacyBlur].
 */
@Composable
fun FinAnimatedAmountText(
    amount: Double,
    isMasked: Boolean,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = FinTheme.colors.textPrimary,
    showDecimals: Boolean = false,
    showPlusSign: Boolean = false,
) {
    val reducedMotion = LocalReducedMotion.current
    val animatedValue by animateFloatAsState(
        targetValue = amount.toFloat(),
        animationSpec = if (reducedMotion) {
            tween(durationMillis = 0)
        } else {
            tween(durationMillis = FinMotion.ENTRANCE_MS + 120, easing = FinMotion.EnterEasing)
        },
        label = "finAnimatedAmount",
    )
    val displayAmount = if (reducedMotion) amount else animatedValue.toDouble()
    FinAmountText(
        amount = displayAmount,
        isMasked = isMasked,
        style = style,
        color = color,
        showDecimals = showDecimals,
        showPlusSign = showPlusSign,
        modifier = modifier,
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
    val fg = if (isPositive) colors.gain else colors.loss
    val bg = if (isPositive) colors.gainSubtle else colors.lossSubtle

    val text = buildString {
        if (deltaAmount != null) {
            append(CurrencyFormatter.formatInr(deltaAmount, showPlusSign = true))
        }
        if (deltaPercent != null) {
            if (deltaAmount != null) append(" (")
            append(CurrencyFormatter.formatPercent(deltaPercent))
            if (deltaAmount != null) append(")")
        }
    }

    val hold = rememberPrivacyHoldReveal(isMasked)
    val spoken = if (hold.effectivelyMasked) {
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
            .privacyBlurVisual(hold.effectivelyMasked, 7.dp)
            .then(hold.holdModifier)
            .then(
                if (hold.effectivelyMasked) {
                    Modifier.clearAndSetSemantics { contentDescription = spoken }
                } else {
                    Modifier
                },
            ),
    ) {
        Icon(
            imageVector = if (isPositive) Icons.Rounded.ArrowDropUp else Icons.Rounded.ArrowDropDown,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(16.dp),
        )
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
