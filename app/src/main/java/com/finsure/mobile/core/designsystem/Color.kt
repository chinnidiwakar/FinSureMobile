package com.finsure.mobile.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class FinColors(
    val isDark: Boolean,
    val isAmoled: Boolean,
    val bgCanvas: Color,
    val surfacePrimary: Color,
    val surfaceSecondary: Color,
    val surfaceTertiary: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val brandPrimary: Color,
    val brandOnPrimary: Color,
    val gain: Color,
    val gainSubtle: Color,
    val loss: Color,
    val lossSubtle: Color,
    val warning: Color,
    // Soft Minimalist Bento tokens
    val heroInk: Color,
    val floatingNavBg: Color,
    val chartMutedBar: Color,
    // Money-flow semantics (kept apart from the asset palette so a transfer is never
    // mistaken for a holding type and a card payment never borrows a gain/loss color).
    val flowTransfer: Color,
    val flowInvestment: Color,
    val flowCardPayment: Color,
    // Asset class palette
    val assetStocks: Color,
    val assetMutualFunds: Color,
    val assetUsStocks: Color,
    val assetRetirement: Color,
    val assetGold: Color,
    val assetFixedDeposit: Color,
)

val LightFinColors = FinColors(
    isDark = false,
    isAmoled = false,
    bgCanvas = Color(0xFFE6E3E9),
    surfacePrimary = Color(0xFFF7F6F9),
    surfaceSecondary = Color(0xFFFFFFFF),
    surfaceTertiary = Color(0xFFD8D7DC),
    borderSubtle = Color(0x140B0605),
    textPrimary = Color(0xFF0B0605),
    textSecondary = Color(0xFF66534F),
    textMuted = Color(0xFFAAA6A6),
    brandPrimary = Color(0xFF9B7AD1),
    brandOnPrimary = Color(0xFFFFFFFF),
    gain = Color(0xFF14865B),
    gainSubtle = Color(0x1E14865B),
    loss = Color(0xFFC8372D),
    lossSubtle = Color(0x1EC8372D),
    warning = Color(0xFFC97316),
    heroInk = Color(0xFF0B0605),
    floatingNavBg = Color(0xFF0B0605),
    chartMutedBar = Color(0xFFD8D7DC),
    flowTransfer = Color(0xFF2F6FD0),
    flowInvestment = Color(0xFF6B4FBD),
    flowCardPayment = Color(0xFFB25E12),
    assetStocks = Color(0xFF9B7AD1),
    assetMutualFunds = Color(0xFF14865B),
    assetUsStocks = Color(0xFFE2939D),
    assetRetirement = Color(0xFFF69A75),
    assetGold = Color(0xFFD99B26),
    assetFixedDeposit = Color(0xFF66534F),
)

val DarkFinColors = FinColors(
    isDark = true,
    isAmoled = false,
    bgCanvas = Color(0xFF110F14),
    surfacePrimary = Color(0xFF1B1820),
    surfaceSecondary = Color(0xFF25212C),
    surfaceTertiary = Color(0xFF302B39),
    borderSubtle = Color(0x18FFFFFF),
    textPrimary = Color(0xFFF7F6F9),
    textSecondary = Color(0xFFC2B7B3),
    textMuted = Color(0xFF88828A),
    brandPrimary = Color(0xFFA98BE0),
    brandOnPrimary = Color(0xFF0B0605),
    gain = Color(0xFF34D399),
    gainSubtle = Color(0x2434D399),
    loss = Color(0xFFF87171),
    lossSubtle = Color(0x24F87171),
    warning = Color(0xFFFBBF24),
    heroInk = Color(0xFFF7F6F9),
    floatingNavBg = Color(0xFF1E1B24),
    chartMutedBar = Color(0xFF2E2A36),
    flowTransfer = Color(0xFF74A7F5),
    flowInvestment = Color(0xFFB49CF5),
    flowCardPayment = Color(0xFFF0B45C),
    assetStocks = Color(0xFFA98BE0),
    assetMutualFunds = Color(0xFF34D399),
    assetUsStocks = Color(0xFFE2939D),
    assetRetirement = Color(0xFFF69A75),
    assetGold = Color(0xFFFBBF24),
    assetFixedDeposit = Color(0xFF9E9490),
)

/**
 * Pure-black OLED variant: the canvas is true #000000 so pixels switch off entirely.
 * Neutral near-black elevated surfaces (#101114 / #17191D) keep the app serious and crisp.
 */
val AmoledFinColors = DarkFinColors.copy(
    isAmoled = true,
    bgCanvas = Color(0xFF000000),
    surfacePrimary = Color(0xFF101114),
    surfaceSecondary = Color(0xFF17191D),
    surfaceTertiary = Color(0xFF22252B),
    borderSubtle = Color(0x1EFFFFFF),
    floatingNavBg = Color(0xFF0A0B0D),
    chartMutedBar = Color(0xFF22252B),
)

val LocalFinColors = staticCompositionLocalOf { LightFinColors }
