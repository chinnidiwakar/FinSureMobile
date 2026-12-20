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
import com.finsure.mobile.core.sound.LocalSoundEngine
import com.finsure.mobile.core.sound.rememberSoundEngine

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
    amoled: Boolean = false,
    hapticsEnabled: Boolean = true,
    hapticIntensity: HapticIntensity = HapticIntensity.BALANCED,
    soundEnabled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val hapticEngine = rememberHapticEngine(
        enabled = hapticsEnabled,
        intensity = hapticIntensity,
    )
    val soundEngine = rememberSoundEngine(enabled = soundEnabled)
    val reducedMotion = rememberIsReducedMotion()
    val target = when {
        !darkTheme -> LightFinColors
        amoled -> AmoledFinColors
        else -> DarkFinColors
    }
    val animSpec = spring<androidx.compose.ui.graphics.Color>(
        dampingRatio = 0.85f,
        stiffness = Spring.StiffnessMediumLow,
    )
    // Every palette field is animated, not just five of them: the AMOLED variant changes
    // surfaces, borders and the nav background too, and a field left out of this copy
    // silently keeps the old palette's value.
    val bgCanvas by animateColorAsState(target.bgCanvas, animSpec, label = "bgCanvas")
    val surfacePrimary by animateColorAsState(target.surfacePrimary, animSpec, label = "surfacePrimary")
    val surfaceSecondary by animateColorAsState(target.surfaceSecondary, animSpec, label = "surfaceSecondary")
    val surfaceTertiary by animateColorAsState(target.surfaceTertiary, animSpec, label = "surfaceTertiary")
    val borderSubtle by animateColorAsState(target.borderSubtle, animSpec, label = "borderSubtle")
    val textPrimary by animateColorAsState(target.textPrimary, animSpec, label = "textPrimary")
    val textSecondary by animateColorAsState(target.textSecondary, animSpec, label = "textSecondary")
    val textMuted by animateColorAsState(target.textMuted, animSpec, label = "textMuted")
    val brandPrimary by animateColorAsState(target.brandPrimary, animSpec, label = "brandPrimary")
    val brandOnPrimary by animateColorAsState(target.brandOnPrimary, animSpec, label = "brandOnPrimary")
    val gain by animateColorAsState(target.gain, animSpec, label = "gain")
    val gainSubtle by animateColorAsState(target.gainSubtle, animSpec, label = "gainSubtle")
    val loss by animateColorAsState(target.loss, animSpec, label = "loss")
    val lossSubtle by animateColorAsState(target.lossSubtle, animSpec, label = "lossSubtle")
    val warning by animateColorAsState(target.warning, animSpec, label = "warning")
    val heroInk by animateColorAsState(target.heroInk, animSpec, label = "heroInk")
    val floatingNavBg by animateColorAsState(target.floatingNavBg, animSpec, label = "floatingNavBg")
    val chartMutedBar by animateColorAsState(target.chartMutedBar, animSpec, label = "chartMutedBar")
    val flowTransfer by animateColorAsState(target.flowTransfer, animSpec, label = "flowTransfer")
    val flowInvestment by animateColorAsState(target.flowInvestment, animSpec, label = "flowInvestment")
    val flowCardPayment by animateColorAsState(target.flowCardPayment, animSpec, label = "flowCardPayment")
    val assetStocks by animateColorAsState(target.assetStocks, animSpec, label = "assetStocks")
    val assetMutualFunds by animateColorAsState(target.assetMutualFunds, animSpec, label = "assetMutualFunds")
    val assetUsStocks by animateColorAsState(target.assetUsStocks, animSpec, label = "assetUsStocks")
    val assetRetirement by animateColorAsState(target.assetRetirement, animSpec, label = "assetRetirement")
    val assetGold by animateColorAsState(target.assetGold, animSpec, label = "assetGold")
    val assetFixedDeposit by animateColorAsState(target.assetFixedDeposit, animSpec, label = "assetFixedDeposit")

    val finColors = target.copy(
        bgCanvas = bgCanvas,
        surfacePrimary = surfacePrimary,
        surfaceSecondary = surfaceSecondary,
        surfaceTertiary = surfaceTertiary,
        borderSubtle = borderSubtle,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textMuted = textMuted,
        brandPrimary = brandPrimary,
        brandOnPrimary = brandOnPrimary,
        gain = gain,
        gainSubtle = gainSubtle,
        loss = loss,
        lossSubtle = lossSubtle,
        warning = warning,
        heroInk = heroInk,
        floatingNavBg = floatingNavBg,
        chartMutedBar = chartMutedBar,
        flowTransfer = flowTransfer,
        flowInvestment = flowInvestment,
        flowCardPayment = flowCardPayment,
        assetStocks = assetStocks,
        assetMutualFunds = assetMutualFunds,
        assetUsStocks = assetUsStocks,
        assetRetirement = assetRetirement,
        assetGold = assetGold,
        assetFixedDeposit = assetFixedDeposit,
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
        LocalSoundEngine provides soundEngine,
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
