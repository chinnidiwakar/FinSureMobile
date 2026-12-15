package com.finsure.mobile.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import com.finsure.mobile.core.haptics.HapticIntensity
import com.finsure.mobile.core.haptics.LocalHapticEngine
import com.finsure.mobile.core.haptics.rememberHapticEngine

object FinSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

val FinShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object FinTheme {
    val colors: FinColors
        @Composable
        @ReadOnlyComposable
        get() = LocalFinColors.current
}

@Composable
fun FinSureTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    hapticsEnabled: Boolean = true,
    hapticIntensity: HapticIntensity = HapticIntensity.BALANCED,
    content: @Composable () -> Unit,
) {
    val hapticEngine = rememberHapticEngine(
        enabled = hapticsEnabled,
        intensity = hapticIntensity,
    )
    val reducedMotion = rememberIsReducedMotion()
    val target = if (darkTheme) DarkFinColors else LightFinColors
    val animSpec = spring<androidx.compose.ui.graphics.Color>(
        dampingRatio = 0.85f,
        stiffness = Spring.StiffnessMediumLow,
    )
    val bgCanvas by animateColorAsState(target.bgCanvas, animSpec, label = "bgCanvas")
    val surfacePrimary by animateColorAsState(target.surfacePrimary, animSpec, label = "surfacePrimary")
    val surfaceSecondary by animateColorAsState(target.surfaceSecondary, animSpec, label = "surfaceSecondary")
    val textPrimary by animateColorAsState(target.textPrimary, animSpec, label = "textPrimary")
    val textSecondary by animateColorAsState(target.textSecondary, animSpec, label = "textSecondary")

    val finColors = target.copy(
        bgCanvas = bgCanvas,
        surfacePrimary = surfacePrimary,
        surfaceSecondary = surfaceSecondary,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
    )

    val m3Scheme = if (darkTheme) {
        darkColorScheme(
            primary = finColors.brandPrimary,
            onPrimary = finColors.brandOnPrimary,
            background = finColors.bgCanvas,
            onBackground = finColors.textPrimary,
            surface = finColors.surfacePrimary,
            onSurface = finColors.textPrimary,
            surfaceVariant = finColors.surfaceSecondary,
            onSurfaceVariant = finColors.textSecondary,
            outline = finColors.borderSubtle,
            error = finColors.loss,
        )
    } else {
        lightColorScheme(
            primary = finColors.brandPrimary,
            onPrimary = finColors.brandOnPrimary,
            background = finColors.bgCanvas,
            onBackground = finColors.textPrimary,
            surface = finColors.surfacePrimary,
            onSurface = finColors.textPrimary,
            surfaceVariant = finColors.surfaceSecondary,
            onSurfaceVariant = finColors.textSecondary,
            outline = finColors.borderSubtle,
            error = finColors.loss,
        )
    }

    CompositionLocalProvider(
        LocalFinColors provides finColors,
        LocalHapticEngine provides hapticEngine,
        LocalReducedMotion provides reducedMotion,
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = FinMaterialTypography,
            shapes = FinShapes,
            content = content,
        )
    }
}
