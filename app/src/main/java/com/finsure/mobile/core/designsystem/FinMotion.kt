package com.finsure.mobile.core.designsystem

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Centralized three-layer Motion Design System:
 * 1. Micro-motion (press compression, icon flips, toggles)
 * 2. Functional motion (navigation, tabs, skeleton->content, expansions)
 * 3. Delight motion (living numbers, progressive charts, success check)
 */
object FinMotion {
    const val MICRO_MS = 130
    const val STANDARD_MS = 220
    const val MODAL_MS = 280
    const val ENTRANCE_MS = 340
    const val PAGE_MS = 300
    const val STAGGER_STEP_MS = 45

    val EnterEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val ExitEasing = CubicBezierEasing(0.4f, 0f, 1f, 1f)

    fun <T> pressSpring() = spring<T>(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMedium,
    )

    fun <T> functionalSpring() = spring<T>(
        dampingRatio = 0.85f,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> delightSpring() = spring<T>(
        dampingRatio = 0.80f,
        stiffness = Spring.StiffnessLow,
    )
}

val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable
fun rememberIsReducedMotion(): Boolean {
    val context = LocalContext.current
    fun readScale(): Boolean = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }.getOrDefault(false)

    var reduced by remember(context) { mutableStateOf(readScale()) }

    DisposableEffect(context) {
        val resolver = context.contentResolver
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = readScale()
            }
        }
        runCatching { resolver.registerContentObserver(uri, false, observer) }
        onDispose {
            runCatching { resolver.unregisterContentObserver(observer) }
        }
    }
    return reduced
}

/**
 * GPU-accelerated press compression (scaleX/scaleY) with spring return.
 * Does not trigger layout passes.
 */
fun Modifier.tactilePress(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed && !reducedMotion) pressedScale else 1f,
        animationSpec = FinMotion.pressSpring(),
        label = "tactilePressScale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

fun Modifier.tactilePress(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    this.tactilePress(interactionSource = source, enabled = enabled, pressedScale = pressedScale)
}

/**
 * Subtle GPU entrance (12dp vertical rise + opacity fade) with capped stagger delay.
 * Plays only when [animate] is true and reduced motion is off.
 */
@Composable
fun StaggeredEntrance(
    index: Int,
    animate: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    val shouldAnimate = animate && !reducedMotion
    val progress = remember(shouldAnimate) { Animatable(if (shouldAnimate) 0f else 1f) }

    LaunchedEffect(shouldAnimate) {
        if (shouldAnimate) {
            delay((index.coerceAtMost(6) * FinMotion.STAGGER_STEP_MS).toLong())
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = FinMotion.ENTRANCE_MS,
                    easing = FinMotion.EnterEasing,
                ),
            )
        }
    }

    val risePx = with(LocalDensity.current) { 12.dp.toPx() }
    Box(
        modifier = modifier.graphicsLayer {
            val v = progress.value
            alpha = v
            translationY = (1f - v) * risePx
        },
    ) {
        content()
    }
}

/**
 * Restrained damped horizontal shake for invalid form/login feedback.
 */
fun Modifier.subtleShake(trigger: Any?): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val offsetX = remember { Animatable(0f) }
    val amplitudePx = with(LocalDensity.current) { 6.dp.toPx() }

    LaunchedEffect(trigger) {
        if (trigger != null && !reducedMotion) {
            offsetX.snapTo(0f)
            val targets = listOf(-amplitudePx, amplitudePx * 0.7f, -amplitudePx * 0.4f, 0f)
            targets.forEach { target ->
                offsetX.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 55),
                )
            }
        }
    }

    this.graphicsLayer { translationX = offsetX.value }
}

@Composable
fun AnimatedSuccessCheck(
    visible: Boolean,
    tint: Color = FinTheme.colors.gain,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.5f,
        animationSpec = if (reducedMotion) tween(0) else FinMotion.delightSpring(),
        label = "successCheckScale",
    )
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(FinMotion.MICRO_MS)) + expandVertically(),
        exit = fadeOut(tween(FinMotion.MICRO_MS)) + shrinkVertically(),
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = "Success",
            tint = tint,
            modifier = modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        )
    }
}
