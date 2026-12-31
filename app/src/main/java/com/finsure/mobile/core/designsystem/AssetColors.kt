package com.finsure.mobile.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object AssetColors {

    @Composable
    fun colorFor(holdingType: String): Color {
        val colors = FinTheme.colors
        return when (holdingType) {
            "stock" -> colors.assetStocks
            "mutual_fund" -> colors.assetMutualFunds
            "us_stock" -> colors.assetUsStocks
            "nps", "epf", "ppf" -> colors.assetRetirement
            "gold" -> colors.assetGold
            "fd" -> colors.assetFixedDeposit
            "crypto" -> colors.assetUsStocks
            "property", "vehicle", "other_asset", "other" -> colors.brandPrimary
            "savings_account", "current_account", "wallet", "credit_card" -> colors.brandPrimary
            else -> colors.textMuted
        }
    }
}
