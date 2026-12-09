package com.finsure.mobile.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class FinColors(
    val isDark: Boolean,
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
    val assetStocks: Color,
    val assetMutualFunds: Color,
    val assetUsStocks: Color,
    val assetRetirement: Color,
    val assetGold: Color,
    val assetFixedDeposit: Color,
)

val DarkFinColors = FinColors(
    isDark = true,
    bgCanvas = Color(0xFF090B0E),
    surfacePrimary = Color(0xFF11141A),
    surfaceSecondary = Color(0xFF181C24),
    surfaceTertiary = Color(0xFF212733),
    borderSubtle = Color(0xFF232936),
    textPrimary = Color(0xFFF5F7FA),
    textSecondary = Color(0xFF9AA4B2),
    textMuted = Color(0xFF667085),
    brandPrimary = Color(0xFF4F8CFF),
    brandOnPrimary = Color(0xFFFFFFFF),
    gain = Color(0xFF16C784),
    gainSubtle = Color(0x2416C784),
    loss = Color(0xFFF04438),
    lossSubtle = Color(0x24F04438),
    warning = Color(0xFFF79009),
    assetStocks = Color(0xFF4F8CFF),
    assetMutualFunds = Color(0xFF16C784),
    assetUsStocks = Color(0xFFA855F7),
    assetRetirement = Color(0xFF14B8A6),
    assetGold = Color(0xFFF59E0B),
    assetFixedDeposit = Color(0xFF64748B),
)

val LightFinColors = FinColors(
    isDark = false,
    bgCanvas = Color(0xFFF6F8FA),
    surfacePrimary = Color(0xFFFFFFFF),
    surfaceSecondary = Color(0xFFEEF1F5),
    surfaceTertiary = Color(0xFFE3E8EF),
    borderSubtle = Color(0xFFE2E8F0),
    textPrimary = Color(0xFF0D1117),
    textSecondary = Color(0xFF475467),
    textMuted = Color(0xFF98A2B3),
    brandPrimary = Color(0xFF1D63ED),
    brandOnPrimary = Color(0xFFFFFFFF),
    gain = Color(0xFF0E9F6E),
    gainSubtle = Color(0x1F0E9F6E),
    loss = Color(0xFFD92D20),
    lossSubtle = Color(0x1FD92D20),
    warning = Color(0xFFDC6803),
    assetStocks = Color(0xFF1D63ED),
    assetMutualFunds = Color(0xFF0E9F6E),
    assetUsStocks = Color(0xFF7E22CE),
    assetRetirement = Color(0xFF0F766E),
    assetGold = Color(0xFFD97706),
    assetFixedDeposit = Color(0xFF475569),
)

val LocalFinColors = staticCompositionLocalOf { DarkFinColors }
