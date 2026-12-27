package com.finsure.mobile.core.designsystem

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.finsure.mobile.core.haptics.LocalHapticEngine
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.data.model.MonthlySpendDto
import kotlin.math.abs

@Composable
fun BentoCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    containerColor: Color = FinTheme.colors.surfacePrimary,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(cornerRadius),
        border = BorderStroke(1.dp, FinTheme.colors.borderSubtle),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(FinSpacing.lg),
            content = content,
        )
    }
}

/**
 * Hero surface: theme-aware subtle gradient with a soft top-right accent highlight,
 * hairline top edge, and a quiet embossed rupee mark.
 * Uses a light pearl surface in Light mode, deep graphite in Dark mode, and near-black in AMOLED.
 */
@Composable
fun GradientHeroCard(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = FinTheme.colors
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (!colors.isDark) Modifier.border(1.dp, colors.borderSubtle, shape) else Modifier,
            )
            .drawBehind {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = when {
                            !colors.isDark -> listOf(Color(0xFFFFFFFF), Color(0xFFF6F4F9), Color(0xFFEDEAF2))
                            colors.isAmoled -> listOf(Color(0xFF141317), Color(0xFF0A090C), Color(0xFF000000))
                            else -> listOf(Color(0xFF2A2630), Color(0xFF1B1820), Color(0xFF121016))
                        },
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                )
                // One soft highlight sweeping off the top-right corner.
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colors.brandPrimary.copy(
                                alpha = when {
                                    !colors.isDark -> 0.14f
                                    colors.isAmoled -> 0.20f
                                    else -> 0.26f
                                },
                            ),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.06f),
                        radius = size.width * 0.62f,
                    ),
                )
                // A cool counterlight low-left keeps the two corners from reading as a flat wash.
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF8FB4D9).copy(alpha = if (colors.isDark) 0.07f else 0.08f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.10f, size.height * 0.92f),
                        radius = size.width * 0.55f,
                    ),
                )
            }
            .drawWithContent {
                drawContent()
                // Hairline top edge that catches the light, like a polished bezel.
                val edgeColor = if (colors.isDark) Color.White else Color.White
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            edgeColor.copy(alpha = 0f),
                            edgeColor.copy(alpha = if (colors.isDark) 0.22f else 0.70f),
                            edgeColor.copy(alpha = 0f),
                        ),
                    ),
                    start = Offset(size.width * 0.10f, 1f),
                    end = Offset(size.width * 0.90f, 1f),
                    strokeWidth = 1f,
                )
            },
    ) {
        // A single embossed rupee mark, tucked into the corner as a quiet signature.
        Icon(
            imageVector = Icons.Rounded.CurrencyRupee,
            contentDescription = null,
            tint = if (colors.isDark) {
                Color.White.copy(alpha = 0.045f)
            } else {
                colors.textPrimary.copy(alpha = 0.045f)
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 18.dp, y = (-10).dp)
                .size(132.dp)
                .rotate(-10f),
        )
        Box(
            modifier = Modifier.padding(22.dp),
            content = content,
        )
    }
}

@Composable
fun WalletSourceCard(
    account: HoldingDto,
    totalAssets: Double,
    isMasked: Boolean,
    animateOnMount: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val colors = FinTheme.colors
    val balance = if (account.isAsset) account.balance else -abs(account.balance)
    val ratio = if (totalAssets > 0.0) {
        (abs(account.balance) / totalAssets).toFloat().coerceIn(0.06f, 1f)
    } else {
        0.25f
    }
    val animatedRatio by animateFloatAsState(
        targetValue = ratio,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow),
        label = "walletProgress",
    )
    val barFill = if (animateOnMount) animatedRatio else ratio

    BentoCard(
        cornerRadius = 22.dp,
        containerColor = colors.surfacePrimary,
        modifier = modifier.width(176.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = (account.institution ?: account.holdingType).replace("_", " ").uppercase(),
                style = FinLabelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            val mask = account.mask
            if (!mask.isNullOrBlank()) {
                Text(
                    text = mask,
                    style = FinLabelSmall,
                    color = colors.textMuted,
                )
            }
        }
        Spacer(modifier = Modifier.height(FinSpacing.sm))
        Text(
            text = account.nickname,
            style = FinBodyMedium,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        FinAmountText(
            amount = balance,
            isMasked = isMasked,
            style = FinTitleMedium,
            color = if (account.isAsset || isMasked) colors.textPrimary else colors.loss,
        )
        Spacer(modifier = Modifier.height(FinSpacing.md))
        // Thin pill-shaped spending/share progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(colors.chartMutedBar),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(barFill)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (account.isAsset) colors.brandPrimary else colors.loss),
            )
        }
    }
}

@Composable
fun TwelveMonthBarChart(
    months: List<MonthlySpendDto>,
    isMasked: Boolean,
    animateOnMount: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val colors = FinTheme.colors
    val haptics = LocalHapticEngine.current
    val items = remember(months) { months.takeLast(12) }
    var selectedIdx by remember(items) { mutableIntStateOf((items.lastIndex).coerceAtLeast(0)) }

    var mountReady by remember { mutableStateOf(!animateOnMount) }
    LaunchedEffect(items) { mountReady = true }

    if (items.isEmpty()) {
        Text("No monthly spend history yet.", style = FinBodyMedium, color = colors.textSecondary)
        return
    }

    val maxSpend = (items.maxOfOrNull { it.total } ?: 1.0).coerceAtLeast(1.0)
    val selected = items.getOrNull(selectedIdx) ?: items.last()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Text(
                    text = "SPENT \u00B7 ${selected.month}",
                    style = FinLabelSmall,
                    color = colors.textSecondary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                FinAmountText(
                    amount = selected.total,
                    isMasked = isMasked,
                    style = FinTitleLarge,
                    color = colors.textPrimary,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("INCOME", style = FinLabelSmall, color = colors.textSecondary)
                Spacer(modifier = Modifier.height(2.dp))
                FinAmountText(
                    amount = selected.income,
                    isMasked = isMasked,
                    style = FinTitleMedium,
                    color = colors.gain,
                )
            }
        }

        Spacer(modifier = Modifier.height(FinSpacing.lg))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .fillMaxWidth()
                .height(118.dp)
                .padding(horizontal = 4.dp),
        ) {
            items.forEachIndexed { idx, monthItem ->
                val isSelected = idx == selectedIdx
                val targetRatio = if (mountReady) {
                    (monthItem.total / maxSpend).toFloat().coerceIn(0.10f, 1f)
                } else {
                    0.05f
                }
                val animatedHeightRatio by animateFloatAsState(
                    targetValue = targetRatio,
                    animationSpec = spring(
                        dampingRatio = 0.80f,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    label = "barHeight_$idx",
                )
                val barColor by animateColorAsState(
                    targetValue = if (isSelected) colors.brandPrimary else colors.chartMutedBar,
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium),
                    label = "barColor_$idx",
                )
                val monthAbbr = monthItem.month.takeLast(2)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            if (selectedIdx != idx) {
                                haptics.selection()
                                selectedIdx = idx
                            }
                        },
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(14.dp)
                                .fillMaxHeight(animatedHeightRatio)
                                .clip(RoundedCornerShape(999.dp))
                                .background(barColor),
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = monthAbbr,
                        style = FinLabelSmall,
                        color = if (isSelected) colors.textPrimary else colors.textMuted,
                    )
                }
            }
        }
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    color: Color,
    trackColor: Color,
    size: Dp = 44.dp,
    strokeWidth: Dp = 5.dp,
    animateOnMount: Boolean = true,
    modifier: Modifier = Modifier,
) {
    var mounted by remember { mutableStateOf(!animateOnMount) }
    LaunchedEffect(Unit) { mounted = true }

    val animatedProgress by animateFloatAsState(
        targetValue = if (mounted) progress.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow),
        label = "ringSweep",
    )

    Canvas(modifier = modifier.size(size)) {
        val strokePx = strokeWidth.toPx()
        drawArc(
            color = trackColor,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * animatedProgress,
            useCenter = false,
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
    }
}

data class FloatingNavItem(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
)

private val GLASS_BLUR_RADIUS = 16.dp

/**
 * Some GPU/driver combos (seen on tablets and software-GL emulators) reject
 * `RenderEffect.createBlurEffect` with an IllegalArgumentException for a given
 * radius. Haze rethrows that from the draw phase, which crashes the whole app.
 * Probe once with the exact radius we pass so we can fall back to Haze's scrim
 * instead of letting the draw throw.
 */
private fun canCreateBlurEffect(radiusPx: Float): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
    return runCatching {
        android.graphics.RenderEffect.createBlurEffect(
            radiusPx,
            radiusPx,
            android.graphics.Shader.TileMode.CLAMP,
        )
        true
    }.getOrDefault(false)
}

/**
 * Apple iOS 26-inspired Liquid Glass surface:
 * - Zero `Surface.shadowElevation` on transparent layers (eliminates muddy fill & polygon artifacts).
 * - Crisp GPU-accelerated frosted refraction via Haze on Android 12+ with bright translucent fallback below.
 * - Diagonal specular rim light catching the top-left edge for real optical lens curvature.
 */
@Composable
private fun Modifier.liquidGlass(
    hazeState: HazeState?,
    isDark: Boolean,
    shape: Shape,
): Modifier {
    val blurRadiusPx = with(LocalDensity.current) { GLASS_BLUR_RADIUS.toPx() }
    val blurSupported = remember(blurRadiusPx) { canCreateBlurEffect(blurRadiusPx) }
    val tintBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.06f),
            ),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.68f),
                Color.White.copy(alpha = 0.46f),
            ),
        )
    }
    val hazeTint = if (isDark) {
        HazeTint(Color(0xFF1A1A1E).copy(alpha = 0.34f))
    } else {
        HazeTint(Color.White.copy(alpha = 0.52f))
    }
    val borderBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.42f),
                Color.White.copy(alpha = 0.10f),
                Color.White.copy(alpha = 0.22f),
            ),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.96f),
                Color.Black.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.72f),
            ),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    }
    val style = HazeStyle(
        backgroundColor = if (isDark) Color(0xFF0A0A0C) else Color(0xFFF6F5F8),
        tint = hazeTint,
        blurRadius = GLASS_BLUR_RADIUS,
        noiseFactor = 0.015f,
    )
    return this
        .clip(shape)
        .then(
            if (hazeState != null) {
                Modifier.hazeEffect(state = hazeState, style = style) {
                    // When the device can't create the blur RenderEffect for this radius,
                    // disable blur so Haze draws its scrim fallback rather than throwing
                    // from the draw phase.
                    blurEnabled = blurSupported
                }
            } else {
                Modifier
            },
        )
        .background(tintBrush)
        .border(BorderStroke(1.dp, borderBrush), shape)
}

@Composable
fun FloatingBottomNav(
    items: List<FloatingNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    isCompact: Boolean = false,
    onExpandRequest: () -> Unit = {},
    hazeState: HazeState? = null,
    showFab: Boolean = false,
    onFabClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = FinTheme.colors
    val haptics = LocalHapticEngine.current
    val reducedMotion = LocalReducedMotion.current

    val pillShape = RoundedCornerShape(999.dp)
    val activePillColor = if (colors.isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.88f)
    val activePillBorder = if (colors.isDark) Color.White.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.06f)
    val activeContentColor = if (colors.isDark) Color(0xFFFFFFFF) else Color(0xFF0B0605)
    val inactiveContentColor = if (colors.isDark) Color.White.copy(alpha = 0.62f) else Color(0xFF5A555E)

    val animSpec = if (reducedMotion) {
        spring<Dp>(stiffness = Spring.StiffnessHigh)
    } else {
        spring<Dp>(dampingRatio = 0.86f, stiffness = Spring.StiffnessMedium)
    }
    val outerHorizontalPadding by animateDpAsState(
        targetValue = if (isCompact) 36.dp else 18.dp,
        animationSpec = animSpec,
        label = "navOuterHPad",
    )
    val outerVerticalPadding by animateDpAsState(
        targetValue = if (isCompact) 8.dp else 14.dp,
        animationSpec = animSpec,
        label = "navOuterVPad",
    )
    val innerHorizontalPadding by animateDpAsState(
        targetValue = if (isCompact) 6.dp else 8.dp,
        animationSpec = animSpec,
        label = "navInnerHPad",
    )
    val innerVerticalPadding by animateDpAsState(
        targetValue = if (isCompact) 4.dp else 6.dp,
        animationSpec = animSpec,
        label = "navInnerVPad",
    )
    val tabHeight by animateDpAsState(
        targetValue = if (isCompact) 34.dp else 42.dp,
        animationSpec = animSpec,
        label = "navTabHeight",
    )
    val fabSize by animateDpAsState(
        targetValue = if (isCompact) 42.dp else 54.dp,
        animationSpec = animSpec,
        label = "navFabSize",
    )
    val fabIconSize by animateDpAsState(
        targetValue = if (isCompact) 20.dp else 24.dp,
        animationSpec = animSpec,
        label = "navFabIconSize",
    )
    val iconSizeSelected by animateDpAsState(
        targetValue = if (isCompact) 18.dp else 21.dp,
        animationSpec = animSpec,
        label = "navIconSel",
    )
    val iconSizeIdle by animateDpAsState(
        targetValue = if (isCompact) 17.dp else 20.dp,
        animationSpec = animSpec,
        label = "navIconIdle",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = outerHorizontalPadding, vertical = outerVerticalPadding),
    ) {
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .widthIn(max = 460.dp)
                .liquidGlass(hazeState = hazeState, isDark = colors.isDark, shape = pillShape),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = innerHorizontalPadding, vertical = innerVerticalPadding),
            ) {
                items.forEachIndexed { index, item ->
                    val selected = index == selectedIndex
                    val pillBg by animateColorAsState(
                        targetValue = if (selected) activePillColor else Color.Transparent,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                        label = "navPillBg",
                    )
                    val contentTint by animateColorAsState(
                        targetValue = if (selected) activeContentColor else inactiveContentColor,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                        label = "navTint",
                    )
                    val horizPadding by animateDpAsState(
                        targetValue = when {
                            isCompact -> 10.dp
                            selected -> 14.dp
                            else -> 12.dp
                        },
                        animationSpec = animSpec,
                        label = "navPad",
                    )

                    val tabInteraction = remember { MutableInteractionSource() }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .height(tabHeight)
                            .tactilePress(interactionSource = tabInteraction, pressedScale = 0.94f)
                            .clip(pillShape)
                            .background(pillBg)
                            .then(
                                if (selected) {
                                    Modifier.border(BorderStroke(0.5.dp, activePillBorder), pillShape)
                                } else {
                                    Modifier
                                },
                            )
                            .clickable(
                                interactionSource = tabInteraction,
                                indication = null,
                            ) {
                                if (isCompact) {
                                    onExpandRequest()
                                }
                                if (selectedIndex != index) {
                                    haptics.navigationSelection()
                                    onSelect(index)
                                }
                            }
                            .padding(horizontal = horizPadding),
                    ) {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.icon,
                            contentDescription = item.label,
                            tint = contentTint,
                            modifier = Modifier.size(if (selected) iconSizeSelected else iconSizeIdle),
                        )
                        AnimatedVisibility(
                            visible = selected && !isCompact,
                            enter = expandHorizontally(
                                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMedium),
                            ) + fadeIn(),
                            exit = shrinkHorizontally(
                                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMedium),
                            ) + fadeOut(),
                        ) {
                            Row {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = item.label,
                                    style = FinLabelSmall,
                                    color = contentTint,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showFab,
            enter = expandHorizontally(
                animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMedium),
            ) + scaleIn(
                initialScale = 0.7f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
            ) + fadeIn(),
            exit = shrinkHorizontally(
                animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMedium),
            ) + scaleOut(
                targetScale = 0.7f,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMedium),
            ) + fadeOut(),
        ) {
            val fabInteraction = remember { MutableInteractionSource() }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(fabSize)
                        .tactilePress(interactionSource = fabInteraction, pressedScale = 0.90f)
                        .liquidGlass(hazeState = hazeState, isDark = colors.isDark, shape = CircleShape)
                        .clickable(
                            interactionSource = fabInteraction,
                            indication = null,
                        ) {
                            haptics.mediumTap()
                            onFabClick()
                        },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add transaction",
                        tint = activeContentColor,
                        modifier = Modifier.size(fabIconSize),
                    )
                }
            }
        }
    }
}
