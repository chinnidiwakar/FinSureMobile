package com.finsure.mobile.feature.accounts

import com.finsure.mobile.data.model.HoldingCreateRequest
import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.data.model.HoldingUpdateRequest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.math.BigDecimal
import java.time.LocalDate

sealed interface HoldingFormMode {
    data object Add : HoldingFormMode
    data class Edit(val original: HoldingDto) : HoldingFormMode
}

data class HoldingTypeOption(val value: String, val label: String)

val MANUAL_HOLDING_TYPES = listOf(
    HoldingTypeOption("savings_account", "Savings"),
    HoldingTypeOption("current_account", "Current"),
    HoldingTypeOption("credit_card", "Credit Card"),
    HoldingTypeOption("wallet", "Wallet"),
    HoldingTypeOption("fd", "Fixed Deposit"),
    HoldingTypeOption("ppf", "PPF"),
    HoldingTypeOption("nps", "NPS"),
    HoldingTypeOption("gold", "Gold"),
    HoldingTypeOption("property", "Property"),
    HoldingTypeOption("vehicle", "Vehicle"),
    HoldingTypeOption("crypto", "Crypto"),
    HoldingTypeOption("stock", "Stock"),
    HoldingTypeOption("mutual_fund", "Mutual Fund"),
    HoldingTypeOption("other_asset", "Other Asset"),
    HoldingTypeOption("other_liability", "Other Debt"),
    HoldingTypeOption("other", "Other"),
)

val CURRENCY_OPTIONS = listOf("INR", "USD", "EUR", "GBP", "AED", "SGD")
private val LIABILITY_TYPES = setOf("credit_card", "other_liability")
private val LIVE_MANUAL_TYPES = setOf("stock", "etf", "mutual_fund", "crypto")

private val BANK_TYPES = setOf("savings_account", "current_account")
private val RETIREMENT_TYPES = setOf("ppf", "nps")
private val INSTITUTION_TYPES = setOf(
    "savings_account", "current_account", "fd", "credit_card", "wallet", "ppf", "nps",
)

data class HoldingFormState(
    val holdingType: String = "savings_account",
    val nickname: String = "",
    val institution: String = "",
    val currency: String = "INR",
    val accountNumber: String = "",
    val ifscCode: String = "",
    val last4: String = "",
    val creditLimit: String = "",
    val statementDay: String = "",
    val dueDays: String = "",
    val principalAmount: String = "",
    val interestRate: String = "",
    val startDate: String = "",
    val maturityDate: String = "",
    val openingDate: String = "",
    val schemeCode: String = "",
    val tier: String = "Tier I",
    val units: String = "",
    val investedValue: String = "",
    val metal: String = "gold",
    val platform: String = "",
    val quantityGrams: String = "",
    val purity: String = "",
    val formType: String = "",
    val purchaseDate: String = "",
    val tradingSymbol: String = "",
    val quantity: String = "",
    val balanceInput: String = "",
    val isActive: Boolean = true,
) {
    val isBank: Boolean get() = holdingType in BANK_TYPES
    val isRetirement: Boolean get() = holdingType in RETIREMENT_TYPES
    val isCreditCard: Boolean get() = holdingType == "credit_card"
    val isWallet: Boolean get() = holdingType == "wallet"
    val isFd: Boolean get() = holdingType == "fd"
    val isGold: Boolean get() = holdingType == "gold"
    val isNps: Boolean get() = holdingType == "nps"
    val isPpf: Boolean get() = holdingType == "ppf"
    val isLiveManual: Boolean get() = holdingType in LIVE_MANUAL_TYPES
    val showInstitution: Boolean get() = holdingType in INSTITUTION_TYPES

    fun validate(): String? {
        if (nickname.isBlank()) return "Enter a nickname"

        fun invalidNumber(raw: String, label: String): String? {
            if (raw.isBlank()) return null
            return if (raw.toDoubleOrNull() == null) "Enter a valid number for $label" else null
        }

        fun invalidInt(raw: String, label: String, range: IntRange): String? {
            if (raw.isBlank()) return null
            val value = raw.toDoubleOrNull()?.toInt() ?: return "Enter a whole number for $label"
            return if (value in range) null else "$label must be between ${range.first} and ${range.last}"
        }

        fun invalidDate(raw: String, label: String): String? {
            if (raw.isBlank()) return null
            return runCatching { LocalDate.parse(raw.trim()) }.fold(
                onSuccess = { null },
                onFailure = { "$label must be YYYY-MM-DD" },
            )
        }

        listOf(
            invalidNumber(creditLimit, "credit limit"),
            invalidInt(statementDay, "statement day", 1..31),
            invalidInt(dueDays, "due days", 1..60),
            invalidNumber(principalAmount, "principal"),
            invalidNumber(interestRate, "interest rate"),
            invalidNumber(units, "units"),
            invalidNumber(investedValue, "invested amount"),
            invalidNumber(quantityGrams, "quantity"),
            invalidNumber(quantity, "quantity"),
            invalidNumber(balanceInput, "balance"),
            invalidDate(startDate, "start date"),
            invalidDate(maturityDate, "maturity date"),
            invalidDate(openingDate, "opening date"),
            invalidDate(purchaseDate, "purchase date"),
        ).firstOrNull { it != null }?.let { return it }

        if (balanceInput.isNotBlank() && (balanceInput.toDoubleOrNull() ?: 0.0) < 0.0) {
            return "Balance can't be negative"
        }
        return null
    }

    fun balanceValue(): Double? =
        balanceInput.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()?.takeIf { it >= 0.0 }

    fun toCreateRequest(): HoldingCreateRequest = HoldingCreateRequest(
        holdingType = holdingType,
        nickname = nickname.trim(),
        institution = institutionForSave(),
        currency = currency,
        isAsset = holdingType !in LIABILITY_TYPES,
        metadata = toMetadata(original = null),
    )

    fun toUpdateRequest(original: HoldingDto): HoldingUpdateRequest = HoldingUpdateRequest(
        nickname = nickname.trim(),
        institution = institutionForSave(),
        isActive = isActive,
        metadata = toMetadata(original = original.metadata),
    )

    private fun institutionForSave(): String? =
        if (showInstitution) institution.trim() else null

    /**
     * Builds the full metadata object. On edit we start from the existing metadata so
     * unknown keys (gold purchase lots, NPS asset_class, ingest hints) survive, then
     * overwrite/remove only the keys this form owns for the holding type.
     */
    fun toMetadata(original: JsonObject?): JsonObject {
        val map = original?.toMutableMap() ?: mutableMapOf()
        managedKeys(holdingType).forEach { map.remove(it) }

        fun putText(key: String, value: String) {
            val trimmed = value.trim()
            if (trimmed.isNotEmpty()) map[key] = JsonPrimitive(trimmed)
        }

        fun putNumber(key: String, raw: String) {
            val text = raw.trim()
            if (text.isNotEmpty()) text.toDoubleOrNull()?.let { map[key] = JsonPrimitive(it) }
        }

        fun putInt(key: String, raw: String) {
            val text = raw.trim()
            if (text.isNotEmpty()) text.toDoubleOrNull()?.toInt()?.let { map[key] = JsonPrimitive(it) }
        }

        when (holdingType) {
            in BANK_TYPES -> {
                putText("account_number", accountNumber.filter { it.isDigit() })
                putText("ifsc_code", ifscCode.uppercase())
            }
            "credit_card" -> {
                putText("last4", last4.filter { it.isDigit() }.take(4))
                putNumber("credit_limit", creditLimit)
                putInt("statement_day", statementDay)
                putInt("due_days_after_statement", dueDays)
            }
            "wallet" -> putText("last4", last4.filter { it.isDigit() }.take(4))
            "fd" -> {
                putText("account_number", accountNumber.trim())
                putNumber("principal_amount", principalAmount)
                putNumber("interest_rate", interestRate)
                putText("start_date", startDate)
                putText("maturity_date", maturityDate)
            }
            "ppf" -> {
                putText("account_number", accountNumber.trim())
                putText("opening_date", openingDate)
            }
            "nps" -> {
                val pran = accountNumber.trim()
                putText("account_number", pran)
                if (pran.isNotEmpty()) putText("pran_last4", pran.takeLast(4))
                putText("scheme_code", schemeCode.trim().uppercase())
                putText("tier", tier)
                putNumber("units", units)
                putNumber("quantity", units)
                putNumber("invested_value", investedValue)
            }
            in LIVE_MANUAL_TYPES -> {
                putText("trading_symbol", tradingSymbol.trim().uppercase())
                putText("symbol", tradingSymbol.trim().uppercase())
                if (holdingType == "mutual_fund") putText("scheme_code", schemeCode.trim())
                putNumber("quantity", quantity)
                putNumber("units", quantity)
                putNumber("invested_value", investedValue)
            }
            "gold" -> {
                putText("metal", metal.ifBlank { "gold" })
                putText("platform", platform)
                putNumber("quantity_grams", quantityGrams)
                putNumber("quantity", quantityGrams)
                putText("purity", purity)
                putText("form", formType)
                putNumber("invested_value", investedValue)
                val grams = quantityGrams.trim().toDoubleOrNull()
                val invested = investedValue.trim().toDoubleOrNull()
                if (grams != null && grams > 0.0 && invested != null) {
                    map["average_price"] = JsonPrimitive(
                        BigDecimal.valueOf(invested / grams).setScale(2, java.math.RoundingMode.HALF_UP).toDouble(),
                    )
                }
                putText("purchase_date", purchaseDate)
            }
        }
        return JsonObject(map)
    }

    private fun managedKeys(type: String): Set<String> = when (type) {
        in BANK_TYPES -> setOf("account_number", "ifsc_code")
        "credit_card" -> setOf("last4", "credit_limit", "statement_day", "due_days_after_statement")
        "wallet" -> setOf("last4")
        "fd" -> setOf("account_number", "principal_amount", "interest_rate", "start_date", "maturity_date")
        "ppf" -> setOf("account_number", "opening_date")
        "nps" -> setOf("account_number", "pran_last4", "scheme_code", "tier", "units", "quantity", "invested_value")
        "gold" -> setOf(
            "metal", "platform", "quantity_grams", "quantity", "purity", "form",
            "invested_value", "average_price", "purchase_date",
        )
        in LIVE_MANUAL_TYPES -> setOf("trading_symbol", "symbol", "scheme_code", "quantity", "units", "invested_value")
        else -> emptySet()
    }
}

fun holdingFormOf(holding: HoldingDto): HoldingFormState = HoldingFormState(
    holdingType = holding.holdingType,
    nickname = holding.nickname,
    institution = holding.institution.orEmpty(),
    currency = holding.currency,
    accountNumber = holding.accountNumber.orEmpty(),
    ifscCode = holding.ifscCode.orEmpty(),
    last4 = holding.last4.orEmpty(),
    creditLimit = holding.creditLimit.toInputString(),
    statementDay = holding.statementDay?.toString().orEmpty(),
    dueDays = holding.dueDaysAfterStatement?.toString().orEmpty(),
    principalAmount = holding.principalAmount.toInputString(),
    interestRate = holding.interestRate.toInputString(),
    startDate = holding.startDate.orEmpty(),
    maturityDate = holding.maturityDate.orEmpty(),
    openingDate = holding.openingDate.orEmpty(),
    schemeCode = holding.schemeCode.orEmpty(),
    tier = holding.tier.orEmpty().ifBlank { "Tier I" },
    units = (holding.units ?: holding.quantity).toInputString(),
    investedValue = holding.investedValue.toInputString(),
    metal = holding.metal.orEmpty().ifBlank { "gold" },
    platform = holding.platform.orEmpty(),
    quantityGrams = (holding.quantityGrams ?: holding.quantity).toInputString(),
    purity = holding.purity.orEmpty(),
    formType = holding.goldForm.orEmpty(),
    purchaseDate = holding.purchaseDate.orEmpty(),
    tradingSymbol = holding.tradingSymbol.orEmpty(),
    quantity = (holding.quantity ?: holding.units).toInputString(),
    balanceInput = "",
    isActive = holding.isActive,
)

private fun Double?.toInputString(): String {
    if (this == null) return ""
    val value = BigDecimal.valueOf(this).stripTrailingZeros()
    return if (value.scale() <= 0) value.toBigInteger().toString() else value.toPlainString()
}
