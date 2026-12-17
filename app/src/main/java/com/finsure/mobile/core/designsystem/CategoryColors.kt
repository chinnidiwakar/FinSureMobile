package com.finsure.mobile.core.designsystem

import androidx.compose.ui.graphics.Color

/**
 * Mirrors FinOS `docs/design/category-colors.json` (web reader:
 * `FinOS/web/lib/category-colors.ts`) so a category has the same color on every client.
 */
object CategoryColors {

    private val map: Map<String, Color> = mapOf(
        "Food & Dining" to hex("#f97316"),
        "Groceries" to hex("#84cc16"),
        "Transport" to hex("#0ea5e9"),
        "Fuel" to hex("#eab308"),
        "Shopping" to hex("#8b5cf6"),
        "Entertainment" to hex("#ec4899"),
        "Health" to hex("#ef4444"),
        "Utilities" to hex("#06b6d4"),
        "Rent" to hex("#fb923c"),
        "Rent Received" to hex("#f59e0b"),
        "Salary" to hex("#10b981"),
        "Honorarium / Consulting" to hex("#22c55e"),
        "Business / Side Income" to hex("#0d9488"),
        "Interest Income" to hex("#2dd4bf"),
        "Dividend Income" to hex("#14b8a6"),
        "Investments" to hex("#6366f1"),
        "Transfer" to hex("#94a3b8"),
        "EMI" to hex("#f43f5e"),
        "Insurance" to hex("#3b82f6"),
        "Education" to hex("#f59e0b"),
        "Travel" to hex("#38bdf8"),
        "Banking Fees" to hex("#94a3b8"),
        "Credit Card Payment" to hex("#94a3b8"),
        "Refund" to hex("#10b981"),
        "Subscription" to hex("#d946ef"),
        "Lending" to hex("#a855f7"),
        "Other" to hex("#9ca3af"),
    )

    private val defaultColor = hex("#6366f1")

    fun colorFor(category: String?): Color =
        if (category.isNullOrBlank()) defaultColor else map[category] ?: defaultColor

    private fun hex(value: String): Color =
        Color(("FF" + value.removePrefix("#")).toLong(16).toInt())
}
