package com.finsure.mobile.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp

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
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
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
    content: @Composable () -> Unit,
) {
    val finColors = if (darkTheme) DarkFinColors else LightFinColors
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

    CompositionLocalProvider(LocalFinColors provides finColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = FinMaterialTypography,
            shapes = FinShapes,
            content = content,
        )
    }
}
