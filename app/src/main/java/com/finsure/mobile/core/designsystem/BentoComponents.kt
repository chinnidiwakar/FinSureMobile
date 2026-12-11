package com.finsure.mobile.core.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Savings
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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

@Composable
fun GradientHeroCard(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = FinTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .drawBehind {
                // Base diagonal pastel mesh gradient: Lilac -> Dusty Rose -> Soft Peach
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            colors.heroLilac,
                            colors.heroRose,
                            colors.heroPeach,
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                )
                // Soft radial bloom for organic mesh depth
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(if (colors.isDark) 0x339B7AD1 else 0x66E1BACD),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.78f, size.height * 0.22f),
                        radius = size.width * 0.55f,
                    ),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(if (colors.isDark) 0x26F69A75 else 0x55F69A75),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.18f, size.height * 0.88f),
                        radius = size.width * 0.48f,
                    ),
                )
            }
    ) {
        // Subtle editorial finance watermarks at varied low opacities
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CurrencyRupee,
                contentDescription = null,
                tint = colors.heroInk.copy(alpha = 0.065f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-10).dp, y = 10.dp)
                    .size(72.dp)
                    .rotate(-14f),
            )
            Icon(
                imageVector = Icons.Rounded.AccountBalance,
                contentDescription = null,
                tint = colors.heroInk.copy(alpha = 0.045f),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = (-84).dp, y = (-14).dp)
                    .size(44.dp)
                    .rotate(12f),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                contentDescription = null,
                tint = colors.heroInk.copy(alpha = 0.055f),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = 18.dp, y = 26.dp)
                    .size(54.dp)
                    .rotate(-8f),
            )
            Icon(
                imageVector = Icons.Rounded.Savings,
                contentDescription = null,
                tint = colors.heroInk.copy(alpha = 0.045f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-32).dp, y = (-34).dp)
                    .size(40.dp)
                    .rotate(16f),
            )
            Icon(
                imageVector = Icons.Rounded.AccountBalanceWallet,
                contentDescription = null,
                tint = colors.heroInk.copy(alpha = 0.04f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(x = 12.dp, y = 2.dp)
                    .size(34.dp)
                    .rotate(18f),
            )
        }
        Box(
            modifier = Modifier.padding(20.dp),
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
    val balance = if (account.isAsset) account.currentBalance else -abs(account.currentBalance)
    val ratio = if (totalAssets > 0.0) {
        (abs(account.currentBalance) / totalAssets).toFloat().coerceIn(0.06f, 1f)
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
            if (!account.accountMask.isNullOrBlank()) {
                Text(
                    text = "\u2022\u2022${account.accountMask.takeLast(4)}",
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
    val haptics = LocalHapticFeedback.current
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
                .height(118.dp),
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
                    targetValue = if (isSelected) {
                        if (colors.isDark) colors.brandPrimary else colors.textPrimary
                    } else {
                        colors.chartMutedBar
                    },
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
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
)

@Composable
fun FloatingBottomNav(
    items: List<FloatingNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FinTheme.colors
    val haptics = LocalHapticFeedback.current

    val glassBrush = if (colors.isDark) {
        Brush.verticalGradient(
            colors = listOf(Color(0xB3282330), Color(0x8C18151D)),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color(0xC2FFFFFF), Color(0x94F7F6F9)),
        )
    }
    val glassBorder = if (colors.isDark) Color(0x38FFFFFF) else Color(0x8AFFFFFF)
    val activePillColor = if (colors.isDark) Color(0xFFF7F6F9) else Color(0xFF0B0605)
    val activeContentColor = if (colors.isDark) Color(0xFF0B0605) else Color(0xFFFFFFFF)
    val inactiveContentColor = if (colors.isDark) Color(0xFFB8B0AC) else Color(0xFF66534F)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, glassBorder),
            modifier = Modifier
                .widthIn(max = 440.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(glassBrush),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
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
                        targetValue = if (selected) 12.dp else 10.dp,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                        label = "navPad",
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(pillBg)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                if (selectedIndex != index) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(index)
                                }
                            }
                            .padding(horizontal = horizPadding),
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = contentTint,
                            modifier = Modifier.size(19.dp),
                        )
                        AnimatedVisibility(
                            visible = selected,
                            enter = expandHorizontally(
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                            ) + fadeIn(),
                            exit = shrinkHorizontally(
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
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
    }
}
