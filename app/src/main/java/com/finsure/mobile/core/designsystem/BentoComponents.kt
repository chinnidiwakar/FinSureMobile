package com.finsure.mobile.core.designsystem

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsure.mobile.core.adaptive.LocalFinAdaptive
import com.finsure.mobile.core.haptics.LocalHapticEngine
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.data.model.MonthlySpendDto
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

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
    fillWidth: Boolean = false,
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
        modifier = if (fillWidth) modifier.fillMaxWidth() else modifier.width(176.dp),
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
    barHeight: Dp = 118.dp,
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
                .height(barHeight)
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
@OptIn(ExperimentalHazeApi::class)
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
                    // A third-resolution sample is invisible under this blur and much
                    // cheaper for the glass bar/rail (same setting as the HUD reference).
                    inputScale = HazeInputScale.Fixed(0.33f)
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

private val HudTabLabelStyle = FinLabelSmall.copy(
    fontSize = 10.sp,
    lineHeight = 12.sp,
    letterSpacing = 0.1.sp,
    fontWeight = FontWeight.SemiBold,
)

@Composable
private fun hudContentColor(isDark: Boolean): Color =
    if (isDark) Color.White else Color(0xFF111014)

@Composable
private fun hudIndicatorColor(isDark: Boolean): Color =
    if (isDark) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.86f)

@Composable
private fun hudIndicatorBorder(isDark: Boolean): Color =
    if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.06f)

/**
 * Glass HUD bottom navigation for the phone shell.
 *
 * A floating glass capsule with equal-width tabs that always show icon + label,
 * a travelling selection pill (spring travel, lift/squash, drag across tabs),
 * and a standalone circular glass "+" button beside it. Scrolling collapses the
 * capsule to the active tab (inline state), tap re-expands.
 */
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
    onOpenAccount: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = FinTheme.colors
    val haptics = LocalHapticEngine.current
    val reducedMotion = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val pillShape = remember { RoundedCornerShape(percent = 50) }
    val contentColor = hudContentColor(colors.isDark)
    val selectedColor = contentColor
    val unselectedColor = contentColor.copy(alpha = 0.62f)
    val indicatorColor = hudIndicatorColor(colors.isDark)
    val indicatorBorder = hudIndicatorBorder(colors.isDark)

    val safeSelected = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    val currentSelected by rememberUpdatedState(safeSelected)
    val currentRowSize by rememberUpdatedState(rowSize)
    val pillPos = remember { Animatable(safeSelected.toFloat()) }
    val lift = remember { Animatable(0f) }
    var lastSelected by remember { mutableIntStateOf(safeSelected) }
    var lastTick by remember { mutableIntStateOf(safeSelected) }
    val tabSpring = remember { spring<Float>(dampingRatio = 0.76f, stiffness = 420f) }

    LaunchedEffect(safeSelected) {
        if (safeSelected != lastSelected) {
            lastSelected = safeSelected
            lastTick = safeSelected
            if (reducedMotion) {
                pillPos.snapTo(safeSelected.toFloat())
                lift.snapTo(0f)
            } else {
                scope.launch {
                    lift.snapTo(1f)
                    lift.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 520f))
                }
                pillPos.animateTo(safeSelected.toFloat(), tabSpring)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val navMetrics = bottomNavMetrics(maxWidth, isCompact)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = navMetrics.horizontalPadding, vertical = 10.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
            ) {
                val accountInteraction = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(end = navMetrics.sideGap)
                        .size(navMetrics.sideButtonSize)
                        .tactilePress(interactionSource = accountInteraction, pressedScale = 0.90f)
                        .liquidGlass(hazeState = hazeState, isDark = colors.isDark, shape = CircleShape)
                        .clickable(
                            interactionSource = accountInteraction,
                            indication = null,
                        ) {
                            haptics.lightTap()
                            onOpenAccount()
                        },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = "You",
                        tint = contentColor,
                        modifier = Modifier.size(navMetrics.sideIconSize),
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(navMetrics.capsuleHeight)
                        .liquidGlass(hazeState = hazeState, isDark = colors.isDark, shape = pillShape),
                ) {
                    if (isCompact) {
                        val item = items.getOrNull(safeSelected) ?: items.firstOrNull()
                        if (item != null) {
                            val interaction = remember { MutableInteractionSource() }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .tactilePress(interactionSource = interaction, pressedScale = 0.94f)
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                    ) {
                                        haptics.lightTap()
                                        onExpandRequest()
                                    }
                                    .padding(horizontal = navMetrics.activeTabPadding),
                            ) {
                                Icon(
                                    imageVector = item.selectedIcon,
                                    contentDescription = item.label,
                                    tint = contentColor,
                                    modifier = Modifier.size(navMetrics.sideIconSize),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = item.label,
                                    style = FinLabelSmall,
                                    color = contentColor,
                                    maxLines = 1,
                                )
                            }
                        }
                    } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (items.isNotEmpty() && rowSize.width > 0) {
                            val stepPx = rowSize.width.toFloat() / items.size
                            val pillW = with(density) { stepPx.toDp() }
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset((pillPos.value * stepPx).roundToInt(), 0) }
                                    .width(pillW)
                                    .fillMaxHeight()
                                    .padding(4.dp)
                                    .graphicsLayer {
                                        val l = lift.value
                                        scaleX = 1f + 0.04f * l
                                        scaleY = 1f + 0.12f * l
                                    }
                                    .clip(pillShape)
                                    .background(indicatorColor)
                                    .border(BorderStroke(0.5.dp, indicatorBorder), pillShape),
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxSize()
                                .onSizeChanged { rowSize = it }
                                .pointerInput(items.size) {
                                    if (items.isEmpty()) return@pointerInput
                                    detectHorizontalDragGestures(
                                        onDragStart = {
                                            lastTick = pillPos.value.roundToInt()
                                            if (!reducedMotion) scope.launch { lift.snapTo(1f) }
                                        },
                                        onDragCancel = {
                                            scope.launch {
                                                lift.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 500f))
                                                pillPos.animateTo(currentSelected.toFloat(), tabSpring)
                                            }
                                        },
                                        onDragEnd = {
                                            val target = pillPos.value.roundToInt().coerceIn(0, items.lastIndex)
                                            if (target != currentSelected) {
                                                haptics.navigationSelection()
                                                onSelect(target)
                                            } else {
                                                scope.launch {
                                                    lift.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 520f))
                                                    pillPos.animateTo(target.toFloat(), tabSpring)
                                                }
                                            }
                                        },
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            val stepPx = if (currentRowSize.width > 0) {
                                                currentRowSize.width.toFloat() / items.size
                                            } else {
                                                1f
                                            }
                                            val next = (pillPos.value + dragAmount / stepPx)
                                                .coerceIn(0f, items.lastIndex.toFloat())
                                            scope.launch { pillPos.snapTo(next) }
                                            val tick = next.roundToInt()
                                            if (tick != lastTick) {
                                                lastTick = tick
                                                haptics.selection()
                                            }
                                        },
                                    )
                                },
                        ) {
                            items.forEachIndexed { index, item ->
                                val isSelected = index == safeSelected
                                val tint = if (isSelected) selectedColor else unselectedColor
                                val iconScale by animateFloatAsState(
                                    targetValue = if (isSelected) 1.08f else 1f,
                                    animationSpec = if (reducedMotion) {
                                        spring(stiffness = Spring.StiffnessHigh)
                                    } else {
                                        spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)
                                    },
                                    label = "hudTabIconScale",
                                )
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(pillShape)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) {
                                            if (index != safeSelected) {
                                                haptics.navigationSelection()
                                                onSelect(index)
                                            }
                                        },
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) item.selectedIcon else item.icon,
                                        contentDescription = item.label,
                                        tint = tint,
                                        modifier = Modifier
                                            .size(navMetrics.tabIconSize)
                                            .graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            },
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = item.label,
                                        style = HudTabLabelStyle,
                                        color = tint,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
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
                    Spacer(modifier = Modifier.width(navMetrics.sideGap))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(navMetrics.sideButtonSize)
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
                            tint = contentColor,
                            modifier = Modifier.size(navMetrics.sideIconSize),
                        )
                    }
                }
            }
            }
        }
    }
}

/**
 * Glass HUD navigation rail for the tablet shell. Same material, colours and
 * travelling selection pill as the phone dock, oriented vertically; an
 * extended labelled mode takes over on large windows.
 */
@Composable
fun FinNavRail(
    items: List<FloatingNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    userName: String,
    onOpenSettings: () -> Unit,
    onOpenAccount: () -> Unit = onOpenSettings,
    showFab: Boolean,
    onFabClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val adaptive = LocalFinAdaptive.current
    val colors = FinTheme.colors
    val haptics = LocalHapticEngine.current
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val extended = adaptive.railExtended
    val contentColor = hudContentColor(colors.isDark)
    val selectedColor = contentColor
    val unselectedColor = contentColor.copy(alpha = 0.60f)
    val indicatorColor = hudIndicatorColor(colors.isDark)
    val indicatorBorder = hudIndicatorBorder(colors.isDark)
    val railShape = remember { RoundedCornerShape(32.dp) }
    val itemShape = remember { RoundedCornerShape(22.dp) }
    val itemSpacing = 4.dp
    val hasSelection = selectedIndex in items.indices
    val safeSelected = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val pillPos = remember { Animatable(safeSelected.toFloat()) }
    var lastSelected by remember { mutableIntStateOf(safeSelected) }

    LaunchedEffect(selectedIndex, items.size) {
        if (hasSelection && selectedIndex != lastSelected) {
            lastSelected = selectedIndex
            if (reducedMotion) {
                pillPos.snapTo(selectedIndex.toFloat())
            } else {
                pillPos.animateTo(
                    selectedIndex.toFloat(),
                    spring(dampingRatio = 0.78f, stiffness = 420f),
                )
            }
        }
    }

    Box(
        modifier = modifier
            .padding(vertical = 10.dp, horizontal = 8.dp)
            .width(adaptive.railWidth - 16.dp)
            .fillMaxHeight(),
    ) {
        Column(
            horizontalAlignment = if (extended) Alignment.Start else Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .liquidGlass(hazeState = null, isDark = colors.isDark, shape = railShape)
                .padding(vertical = 16.dp, horizontal = if (extended) 12.dp else 6.dp),
        ) {
            if (extended) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(indicatorColor)
                            .border(BorderStroke(0.5.dp, indicatorBorder), CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CurrencyRupee,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("FinSure", style = FinTitleMedium, color = contentColor)
                }
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(indicatorColor)
                        .border(BorderStroke(0.5.dp, indicatorBorder), CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CurrencyRupee,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            if (showFab) {
                val fabInteraction = remember { MutableInteractionSource() }
                if (extended) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(itemShape)
                            .background(indicatorColor)
                            .border(BorderStroke(0.5.dp, indicatorBorder), itemShape)
                            .clickable(
                                interactionSource = fabInteraction,
                                indication = null,
                            ) {
                                haptics.mediumTap()
                                onFabClick()
                            }
                            .padding(horizontal = 14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Add transaction",
                            style = FinBodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = contentColor,
                            maxLines = 1,
                        )
                    }
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .tactilePress(interactionSource = fabInteraction, pressedScale = 0.90f)
                            .clip(CircleShape)
                            .background(indicatorColor)
                            .border(BorderStroke(0.5.dp, indicatorBorder), CircleShape)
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
                            tint = contentColor,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val maxItemHeight = if (extended) 52.dp else 68.dp
                val minItemHeight = 42.dp
                val itemHeight = if (items.isEmpty()) {
                    maxItemHeight
                } else {
                    ((maxHeight - itemSpacing * (items.size - 1)) / items.size)
                        .coerceIn(minItemHeight, maxItemHeight)
                }
                val stepPx = with(density) { (itemHeight + itemSpacing).toPx() }
                if (items.isNotEmpty() && hasSelection) {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(0, (pillPos.value * stepPx).roundToInt()) }
                            .fillMaxWidth()
                            .height(itemHeight)
                            .clip(itemShape)
                            .background(indicatorColor)
                            .border(BorderStroke(0.5.dp, indicatorBorder), itemShape),
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(itemSpacing),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items.forEachIndexed { index, item ->
                        val isSelected = hasSelection && index == selectedIndex
                        val tint = if (isSelected) selectedColor else unselectedColor
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.06f else 1f,
                            animationSpec = if (reducedMotion) {
                                spring(stiffness = Spring.StiffnessHigh)
                            } else {
                                spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)
                            },
                            label = "railIconScale",
                        )
                        val interaction = remember { MutableInteractionSource() }
                        if (extended) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(itemHeight)
                                    .clip(itemShape)
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                    ) {
                                        if (index != selectedIndex) {
                                            haptics.navigationSelection()
                                            onSelect(index)
                                        }
                                    }
                                    .padding(horizontal = 14.dp),
                            ) {
                                Icon(
                                    imageVector = if (isSelected) item.selectedIcon else item.icon,
                                    contentDescription = item.label,
                                    tint = tint,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        },
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = item.label,
                                    style = FinBodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = tint,
                                    maxLines = 1,
                                )
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(itemHeight)
                                    .clip(itemShape)
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                    ) {
                                        if (index != selectedIndex) {
                                            haptics.navigationSelection()
                                            onSelect(index)
                                        }
                                    },
                            ) {
                                Icon(
                                    imageVector = if (isSelected) item.selectedIcon else item.icon,
                                    contentDescription = item.label,
                                    tint = tint,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        },
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = item.label,
                                    style = HudTabLabelStyle,
                                    color = tint,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            val settingsInteraction = remember { MutableInteractionSource() }
            val accountInteraction = remember { MutableInteractionSource() }
            val initial = userName.firstOrNull()?.uppercaseChar()?.toString() ?: "F"
            if (extended) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(itemShape)
                        .clickable(
                            interactionSource = settingsInteraction,
                            indication = null,
                            onClick = onOpenSettings,
                        )
                        .padding(horizontal = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = unselectedColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Settings",
                        style = FinBodyMedium,
                        color = unselectedColor,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(itemShape)
                        .clickable(
                            interactionSource = accountInteraction,
                            indication = null,
                            onClick = onOpenAccount,
                        )
                        .padding(horizontal = 12.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceSecondary)
                            .border(BorderStroke(1.dp, colors.borderSubtle), CircleShape),
                    ) {
                        Text(initial, style = FinLabelSmall, color = colors.textPrimary)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "You",
                        style = FinBodyMedium,
                        color = unselectedColor,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(itemShape)
                        .clickable(
                            interactionSource = settingsInteraction,
                            indication = null,
                            onClick = onOpenSettings,
                        ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = unselectedColor,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Settings",
                        style = HudTabLabelStyle,
                        color = unselectedColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .clip(itemShape)
                        .clickable(
                            interactionSource = accountInteraction,
                            indication = null,
                            onClick = onOpenAccount,
                        ),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceSecondary)
                            .border(BorderStroke(1.dp, colors.borderSubtle), CircleShape),
                    ) {
                        Text(initial, style = FinLabelSmall, color = colors.textPrimary)
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "You",
                        style = HudTabLabelStyle,
                        color = unselectedColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}
