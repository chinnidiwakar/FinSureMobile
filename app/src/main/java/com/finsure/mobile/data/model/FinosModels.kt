package com.finsure.mobile.data.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull

/**
 * Decodes Pydantic `Decimal` values that arrive either as JSON strings ("1234.56")
 * or as JSON numbers (1234.56). Falls back to 0.0 for anything unparseable.
 */
object FlexibleDoubleSerializer : KSerializer<Double> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleDouble", PrimitiveKind.DOUBLE)

    override fun serialize(encoder: Encoder, value: Double) {
        encoder.encodeDouble(value)
    }

    override fun deserialize(decoder: Decoder): Double {
        if (decoder is JsonDecoder) {
            val element = decoder.decodeJsonElement()
            if (element is JsonPrimitive) {
                return element.doubleOrNull ?: element.content.toDoubleOrNull() ?: 0.0
            }
        }
        return decoder.decodeDouble()
    }
}

// ── Auth ─────────────────────────────────────────────────────────────────────

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
)

@Serializable
data class PersonInfo(
    val id: String,
    val name: String,
    val email: String? = null,
    val role: String = "user",
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("mfa_enabled") val mfaEnabled: Boolean = false,
)

@Serializable
data class MfaVerifyLoginRequest(
    @SerialName("challenge_token") val challengeToken: String,
    val code: String,
)

@Serializable
data class LoanDto(
    val id: String,
    val name: String,
    val lender: String? = null,
    @SerialName("loan_type") val loanType: String = "personal",
    @SerialName("principal_amount")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val principalAmount: Double = 0.0,
    @SerialName("outstanding_balance")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val outstandingBalance: Double = 0.0,
    @SerialName("annual_interest_rate")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val annualInterestRate: Double = 0.0,
    @SerialName("tenure_months") val tenureMonths: Int = 0,
    @SerialName("emi_amount")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val emiAmount: Double = 0.0,
    @SerialName("emi_day") val emiDay: Int = 5,
    @SerialName("paid_pct") val paidPct: Double = 0.0,
    @SerialName("months_remaining") val monthsRemaining: Int = 0,
    @SerialName("payoff_date") val payoffDate: String? = null,
)

@Serializable
data class LoansSummaryDto(
    val loans: List<LoanDto> = emptyList(),
    @SerialName("total_outstanding")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val totalOutstanding: Double = 0.0,
    @SerialName("total_monthly_emi")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val totalMonthlyEmi: Double = 0.0,
)

@Serializable
data class RetirementPlanDto(
    @SerialName("current_age") val currentAge: Int = 30,
    @SerialName("retirement_age") val retirementAge: Int = 55,
    @SerialName("life_expectancy") val lifeExpectancy: Int = 85,
    @SerialName("current_corpus")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val currentCorpus: Double = 0.0,
    @SerialName("monthly_contribution")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val monthlyContribution: Double = 0.0,
    @SerialName("monthly_expense_today")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val monthlyExpenseToday: Double = 50000.0,
    @SerialName("expected_return_pct")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val expectedReturnPct: Double = 10.0,
    @SerialName("return_volatility_pct")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val returnVolatilityPct: Double = 12.0,
    @SerialName("inflation_pct")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val inflationPct: Double = 6.0,
    @SerialName("safe_withdrawal_pct")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val safeWithdrawalPct: Double = 4.0,
)

@Serializable
data class RetirementProjectionDto(
    val plan: RetirementPlanDto = RetirementPlanDto(),
    @SerialName("years_to_retirement") val yearsToRetirement: Int = 0,
    @SerialName("fire_number")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val fireNumber: Double = 0.0,
    @SerialName("projected_corpus_at_retirement")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val projectedCorpusAtRetirement: Double = 0.0,
    @SerialName("surplus_or_shortfall")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val surplusOrShortfall: Double = 0.0,
    @SerialName("years_corpus_lasts") val yearsCorpusLasts: Int = 0,
    @SerialName("on_track") val onTrack: Boolean = false,
)

@Serializable
data class MonteCarloRequestDto(
    val plan: RetirementPlanDto,
    val simulations: Int = 2000,
    val seed: Int = 42,
)

@Serializable
data class MonteCarloPointDto(
    val age: Int = 0,
    val year: Int = 0,
    val phase: String = "accumulation",
    @Serializable(with = FlexibleDoubleSerializer::class) val p10: Double = 0.0,
    @Serializable(with = FlexibleDoubleSerializer::class) val p25: Double = 0.0,
    @Serializable(with = FlexibleDoubleSerializer::class) val p50: Double = 0.0,
    @Serializable(with = FlexibleDoubleSerializer::class) val p75: Double = 0.0,
    @Serializable(with = FlexibleDoubleSerializer::class) val p90: Double = 0.0,
    @SerialName("fire_target")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val fireTarget: Double = 0.0,
    @SerialName("annual_contribution")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val annualContribution: Double = 0.0,
    @SerialName("annual_expense_nominal")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val annualExpenseNominal: Double = 0.0,
)

@Serializable
data class MonteCarloResponseDto(
    val plan: RetirementPlanDto = RetirementPlanDto(),
    val simulations: Int = 0,
    val seed: Int = 42,
    @SerialName("years_to_retirement") val yearsToRetirement: Int = 0,
    @SerialName("fire_number")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val fireNumber: Double = 0.0,
    @SerialName("success_probability_pct")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val successProbabilityPct: Double = 0.0,
    @SerialName("median_corpus_at_retirement")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val medianCorpusAtRetirement: Double = 0.0,
    @SerialName("p10_corpus_at_retirement")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val p10CorpusAtRetirement: Double = 0.0,
    @SerialName("p90_corpus_at_retirement")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val p90CorpusAtRetirement: Double = 0.0,
    @SerialName("probability_reaching_fire_target_pct")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val probabilityReachingFireTargetPct: Double = 0.0,
    @SerialName("median_years_corpus_lasts") val medianYearsCorpusLasts: Int = 0,
    @SerialName("on_track_median") val onTrackMedian: Boolean = false,
    val projection: List<MonteCarloPointDto> = emptyList(),
    @SerialName("assumptions_note") val assumptionsNote: String = "",
)

// ── Dashboard ────────────────────────────────────────────────────────────────

@Serializable
data class MonthlySpendDto(
    val month: String,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val total: Double = 0.0,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val income: Double = 0.0,
    @SerialName("txn_count") val txnCount: Int = 0,
)

@Serializable
data class DashboardSummaryDto(
    @SerialName("monthly_spend") val monthlySpend: List<MonthlySpendDto> = emptyList(),
    @SerialName("recent_transactions") val recentTransactions: List<TransactionDto> = emptyList(),
    @SerialName("total_transactions") val totalTransactions: Int = 0,
    val accounts: List<HoldingDto> = emptyList(),
    @SerialName("net_worth")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val netWorth: Double = 0.0,
    @SerialName("net_worth_gross")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val netWorthGross: Double? = null,
    @SerialName("net_worth_own")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val netWorthOwn: Double? = null,
    @SerialName("counterparty_receivable")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val counterpartyReceivable: Double = 0.0,
    @SerialName("counterparty_payable")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val counterpartyPayable: Double = 0.0,
    @SerialName("total_investments")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val totalInvestments: Double = 0.0,
    @SerialName("net_worth_as_of") val netWorthAsOf: String? = null,
    @SerialName("net_worth_synced_at") val netWorthSyncedAt: String? = null,
    @SerialName("fx_missing") val fxMissing: Boolean = false,
    @SerialName("unlinked_loan_liabilities")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val unlinkedLoanLiabilities: Double = 0.0,
)

// ── Holdings / accounts ──────────────────────────────────────────────────────

@Serializable
data class HoldingDto(
    val id: String,
    val nickname: String,
    val institution: String? = null,
    @SerialName("holding_type") val holdingType: String = "savings_account",
    val currency: String = "INR",
    @SerialName("is_asset") val isAsset: Boolean = true,
    @SerialName("is_active") val isActive: Boolean = true,
    /**
     * Kept as the raw JSON object so edits can round-trip unknown keys (gold
     * purchase lots, scheme asset_class, ingest hints) instead of dropping them.
     */
    val metadata: JsonObject? = null,
    @SerialName("current_balance")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val currentBalance: Double? = null,
    @SerialName("current_balance_inr")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val currentBalanceInr: Double? = null,
    @SerialName("fx_missing") val fxMissing: Boolean = false,
    @SerialName("balance_as_of") val balanceAsOf: String? = null,
    val reconciled: Int? = null,
) {
    val mask: String? get() = last4?.takeIf { it.isNotBlank() }?.let { "••$it" }
    val balance: Double get() = currentBalance ?: 0.0
    val balanceInr: Double get() = currentBalanceInr ?: currentBalance ?: 0.0
    val displayType: String get() = holdingType.replace("_", " ")
    val accountGroup: String
        get() = when (holdingType) {
            "savings_account", "current_account" -> "Bank"
            "credit_card" -> "Cards"
            "wallet" -> "Wallets"
            "fd" -> "Fixed Deposits"
            "ppf", "nps", "epf", "gold" -> "Retirement & Gold"
            "stock", "etf", "mutual_fund", "us_stock" -> "Investments"
            "property" -> "Property"
            "vehicle" -> "Vehicles"
            "crypto" -> "Crypto"
            "other_asset", "other" -> "Other Assets"
            "other_liability" -> "Other Debts"
            else -> "Other"
        }

    val isInvestment: Boolean
        get() = holdingType in setOf("stock", "etf", "mutual_fund", "us_stock", "ppf", "nps", "epf", "gold", "fd", "crypto")

    // Metadata accessors — all keys are optional on the wire.
    val last4: String? get() = metadata?.text("last4")
    val accountNumber: String? get() = metadata?.text("account_number")
    val ifscCode: String? get() = metadata?.text("ifsc_code")
    val creditLimit: Double? get() = metadata?.number("credit_limit")
    val statementDay: Int? get() = metadata?.number("statement_day")?.toInt()
    val dueDaysAfterStatement: Int? get() = metadata?.number("due_days_after_statement")?.toInt()
    val investedValue: Double? get() = metadata?.number("invested_value")
    val quantity: Double? get() = metadata?.number("quantity")
    val averagePrice: Double? get() = metadata?.number("average_price")
    val tradingSymbol: String? get() = metadata?.text("trading_symbol")
    val isin: String? get() = metadata?.text("isin")
    val broker: String? get() = metadata?.text("broker")
    val subtype: String? get() = metadata?.text("subtype")
    val schemeCode: String? get() = metadata?.text("scheme_code")
    val tier: String? get() = metadata?.text("tier")
    val units: Double? get() = metadata?.number("units")
    val pranLast4: String? get() = metadata?.text("pran_last4")
    val principalAmount: Double? get() = metadata?.number("principal_amount")
    val interestRate: Double? get() = metadata?.number("interest_rate")
    val startDate: String? get() = metadata?.text("start_date")
    val maturityDate: String? get() = metadata?.text("maturity_date")
    val openingDate: String? get() = metadata?.text("opening_date")
    val metal: String? get() = metadata?.text("metal")
    val platform: String? get() = metadata?.text("platform")
    val quantityGrams: Double? get() = metadata?.number("quantity_grams") ?: metadata?.number("quantity")
    val purity: String? get() = metadata?.text("purity")
    val goldForm: String? get() = metadata?.text("form")
    val purchaseDate: String? get() = metadata?.text("purchase_date")
}

private fun JsonObject.text(key: String): String? {
    val primitive = this[key] as? JsonPrimitive ?: return null
    return primitive.contentOrNull?.takeIf { it.isNotBlank() }
}

private fun JsonObject.number(key: String): Double? {
    val primitive = this[key] as? JsonPrimitive ?: return null
    return primitive.doubleOrNull ?: primitive.contentOrNull?.toDoubleOrNull()
}

@Serializable
data class HoldingCreateRequest(
    @SerialName("holding_type") val holdingType: String,
    val nickname: String,
    val institution: String? = null,
    val currency: String = "INR",
    @SerialName("is_asset") val isAsset: Boolean = true,
    val metadata: JsonObject = JsonObject(emptyMap()),
)

@Serializable
data class HoldingUpdateRequest(
    val nickname: String? = null,
    val institution: String? = null,
    @SerialName("is_active") val isActive: Boolean? = null,
    val metadata: JsonObject? = null,
)

@Serializable
data class HoldingValuationRequest(
    @Serializable(with = FlexibleDoubleSerializer::class)
    val value: Double,
    @SerialName("as_of_date") val asOfDate: String? = null,
)

// ── Transactions ─────────────────────────────────────────────────────────────

@Serializable
data class TransactionDto(
    val id: String,
    @SerialName("txn_date") val txnDate: String,
    @SerialName("txn_time") val txnTime: String? = null,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val amount: Double = 0.0,
    /** Foreign-currency card alert: original currency/value (null for INR rows). */
    @SerialName("fx_currency") val fxCurrency: String? = null,
    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("fx_amount") val fxAmount: Double? = null,
    /** Settled INR, set once the statement posts the row. */
    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("fx_inr_amount") val fxInrAmount: Double? = null,
    @SerialName("txn_type") val txnType: String = "standard",
    @SerialName("description_raw") val descriptionRaw: String = "",
    @SerialName("merchant_clean") val merchantClean: String? = null,
    @SerialName("merchant_id") val merchantId: String? = null,
    @SerialName("txn_ref") val txnRef: String? = null,
    @SerialName("transfer_pair_id") val transferPairId: String? = null,
    val category: String? = null,
    @SerialName("user_category") val userCategory: String? = null,
    val notes: String? = null,
    val nature: String? = null,
    @SerialName("counterparty_id") val counterpartyId: String? = null,
    @SerialName("account_id") val accountId: String = "",
    val source: String = "statement",
    val confidence: String = "confirmed",
    @SerialName("is_pending") val isPending: Boolean = false,
    @SerialName("observation_count") val observationCount: Int = 1,
    @SerialName("needs_review") val needsReview: Boolean = false,
    /** Set when this row came from an ingest event that can be retried from Activity. */
    @SerialName("retry_event_id") val retryEventId: String? = null,
) {
    val displayName: String
        get() = merchantClean?.takeIf { it.isNotBlank() } ?: descriptionRaw.ifBlank { "Unknown transaction" }
    val effectiveCategory: String? get() = userCategory ?: category
    val isCredit: Boolean get() = amount > 0.0
    val isExcludedFromSpend: Boolean
        get() = txnType in setOf("transfer", "cc_payment", "investment")
}

@Serializable
data class PaginatedTransactionsDto(
    val items: List<TransactionDto> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    @SerialName("page_size") val pageSize: Int = 50,
)

@Serializable
data class TransferLegDto(
    val id: String = "",
    @SerialName("txn_date") val txnDate: String = "",
    @Serializable(with = FlexibleDoubleSerializer::class)
    val amount: Double = 0.0,
    @SerialName("description_raw") val descriptionRaw: String = "",
    @SerialName("merchant_clean") val merchantClean: String? = null,
    @SerialName("account_id") val accountId: String = "",
    @SerialName("account_label") val accountLabel: String = "",
    @SerialName("txn_type") val txnType: String = "standard",
    val category: String? = null,
    @SerialName("user_category") val userCategory: String? = null,
) {
    val displayName: String
        get() = merchantClean?.takeIf { it.isNotBlank() }
            ?: descriptionRaw.ifBlank { "Transaction" }
}

@Serializable
data class TransferMatchDto(
    val debit: TransferLegDto,
    val credit: TransferLegDto,
    val confidence: String = "medium",
    val reason: String = "",
    @SerialName("amount_diff")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val amountDiff: Double = 0.0,
    @SerialName("date_diff_days") val dateDiffDays: Int = 0,
    @SerialName("suggested_kind") val suggestedKind: String = "funds_movement",
) {
    val key: String get() = "${debit.id}:${credit.id}"
}

@Serializable
data class TransferConfirmRequest(
    @SerialName("debit_id") val debitId: String,
    @SerialName("credit_id") val creditId: String,
    val kind: String? = null,
)

@Serializable
data class TransferRejectRequest(
    @SerialName("txn_a_id") val txnAId: String,
    @SerialName("txn_b_id") val txnBId: String,
)

@Serializable
data class TransferConfirmResultDto(
    val ok: Boolean = true,
    @SerialName("transfer_pair_id") val transferPairId: String = "",
)

@Serializable
data class StatementDocumentDto(
    val id: String = "",
    val filename: String = "",
    val source: String = "upload",
    @SerialName("content_type") val contentType: String? = null,
    @SerialName("file_size") val fileSize: Int = 0,
    val sha256: String = "",
    @SerialName("statement_period") val statementPeriod: String? = null,
    @SerialName("parser_name") val parserName: String? = null,
    @SerialName("parser_label") val parserLabel: String? = null,
    val status: String = "unsupported",
    val error: String? = null,
    val inserted: Int = 0,
    val skipped: Int = 0,
    @SerialName("holding_id") val holdingId: String? = null,
    @SerialName("holding_nickname") val holdingNickname: String? = null,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
)

@Serializable
data class VaultAssignRequest(
    @SerialName("holding_id") val holdingId: String,
    val password: String? = null,
)

@Serializable
data class UpdateCategoryRequest(
    @SerialName("user_category") val userCategory: String,)

@Serializable
data class UpdateNotesRequest(
    val notes: String?,
)

@Serializable
data class ManualTransactionRequest(
    @SerialName("account_id") val accountId: String,
    @SerialName("txn_date") val txnDate: String,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val amount: Double,
    val direction: String,
    val description: String,
    val merchant: String? = null,
    val category: String? = null,
    @SerialName("txn_type") val txnType: String = "standard",
    val notes: String? = null,
    @SerialName("counter_account_id") val counterAccountId: String? = null,
)

// ── Spend ────────────────────────────────────────────────────────────────────

@Serializable
data class DailySpendDto(
    val day: String,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val total: Double = 0.0,
)

@Serializable
data class CategorySpendDto(
    val category: String = "Uncategorized",
    @Serializable(with = FlexibleDoubleSerializer::class)
    val total: Double = 0.0,
    @SerialName("txn_count") val txnCount: Int = 0,
    @SerialName("user_set_count") val userSetCount: Int = 0,
    val pct: Double = 0.0,
    @SerialName("prev_total")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val prevTotal: Double = 0.0,
)

@Serializable
data class SpendSummaryDto(
    val month: String = "",
    @SerialName("total_spend")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val totalSpend: Double = 0.0,
    @SerialName("total_income")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val totalIncome: Double = 0.0,
    @SerialName("prev_total_spend")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val prevTotalSpend: Double = 0.0,
    @SerialName("prev_total_income")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val prevTotalIncome: Double = 0.0,
    @SerialName("daily_spend") val dailySpend: List<DailySpendDto> = emptyList(),
    @SerialName("prev_daily_spend") val prevDailySpend: List<DailySpendDto> = emptyList(),
    @SerialName("provisional_count") val provisionalCount: Int = 0,
    @SerialName("provisional_spend")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val provisionalSpend: Double = 0.0,
    @SerialName("uncategorized_count") val uncategorizedCount: Int = 0,
    @SerialName("auto_cat_count") val autoCatCount: Int = 0,
    @SerialName("user_cat_count") val userCatCount: Int = 0,
    @SerialName("review_count") val reviewCount: Int = 0,
    val categories: List<CategorySpendDto> = emptyList(),
    @SerialName("income_categories") val incomeCategories: List<CategorySpendDto> = emptyList(),
) {
    val netSaved: Double get() = totalIncome - totalSpend
    val savingsRatePct: Double
        get() = if (totalIncome > 0.0) (netSaved / totalIncome) * 100.0 else 0.0
    val spendDeltaPct: Double
        get() = if (prevTotalSpend > 0.0) ((totalSpend - prevTotalSpend) / prevTotalSpend) * 100.0 else 0.0
    val incomeDeltaPct: Double
        get() = if (prevTotalIncome > 0.0) ((totalIncome - prevTotalIncome) / prevTotalIncome) * 100.0 else 0.0
}

@Serializable
data class CashflowItemDto(
    val type: String = "expense",
    val label: String = "",
    @Serializable(with = FlexibleDoubleSerializer::class)
    val total: Double = 0.0,
    val pct: Double = 0.0,
    @SerialName("txn_count") val txnCount: Int = 0,
    @SerialName("excluded_from_total") val excludedFromTotal: Boolean = false,
)

@Serializable
data class CashflowSummaryDto(
    val month: String = "",
    @SerialName("total_in")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val totalIn: Double = 0.0,
    @SerialName("total_out")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val totalOut: Double = 0.0,
    val items: List<CashflowItemDto> = emptyList(),
    val note: String? = null,
)

@Serializable
data class BreakdownRowDto(
    val label: String = "",
    @Serializable(with = FlexibleDoubleSerializer::class)
    val total: Double = 0.0,
    @SerialName("txn_count") val txnCount: Int = 0,
)

@Serializable
data class CategoryVsNormalDto(
    val category: String = "",
    @Serializable(with = FlexibleDoubleSerializer::class)
    val current: Double = 0.0,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val prior: Double = 0.0,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val normal: Double = 0.0,
    @SerialName("delta_vs_prior_pct") val deltaVsPriorPct: Double? = null,
    @SerialName("delta_vs_normal_pct") val deltaVsNormalPct: Double? = null,
    val direction: String = "flat",
)

@Serializable
data class SpendingVsNormalDto(
    val month: String = "",
    val window: Int = 3,
    @SerialName("current_total")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val currentTotal: Double = 0.0,
    @SerialName("prior_total")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val priorTotal: Double = 0.0,
    @SerialName("normal_total")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val normalTotal: Double = 0.0,
    @SerialName("normal_months") val normalMonths: List<String> = emptyList(),
    val categories: List<CategoryVsNormalDto> = emptyList(),
    @SerialName("coverage_note") val coverageNote: String? = null,
)

// ── Bills ────────────────────────────────────────────────────────────────────

@Serializable
data class BillDto(
    val id: String,
    val kind: String = "utility",
    val category: String? = null,
    val biller: String,
    @SerialName("account_id") val accountId: String? = null,
    @SerialName("amount_due")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val amountDue: Double = 0.0,
    @SerialName("min_due")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val minDue: Double? = null,
    @SerialName("due_date") val dueDate: String = "",
    @SerialName("statement_period") val statementPeriod: String? = null,
    val status: String = "open",
    @SerialName("display_status") val displayStatus: String = "upcoming",
    @SerialName("days_until_due") val daysUntilDue: Int = 0,
    val source: String = "manual",
    @SerialName("paid_txn_id") val paidTxnId: String? = null,
    @SerialName("paid_at") val paidAt: String? = null,
    @SerialName("paid_via") val paidVia: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("bill_type") val billType: String = "bill",
    @SerialName("snoozed_until") val snoozedUntil: String? = null,
    @SerialName("is_snoozed") val isSnoozed: Boolean = false,
    @SerialName("installment_no") val installmentNo: Int? = null,
    @SerialName("installment_total") val installmentTotal: Int? = null,
) {
    val isOpen: Boolean get() = status == "open"
    val isSettled: Boolean get() = status == "paid" || status == "dismissed" || status == "skipped"
}

@Serializable
data class BillsSummaryDto(
    @SerialName("open_count") val openCount: Int = 0,
    @SerialName("overdue_count") val overdueCount: Int = 0,
    @SerialName("due_soon_count") val dueSoonCount: Int = 0,
    @SerialName("overdue_total")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val overdueTotal: Double = 0.0,
    @SerialName("due_soon_total")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val dueSoonTotal: Double = 0.0,
)

@Serializable
data class BillPatchRequest(
    val status: String? = null,
    val kind: String? = null,
    val category: String? = null,
    @SerialName("snoozed_until") val snoozedUntil: String? = null,
)

@Serializable
data class BillCreateRequest(
    val kind: String = "utility",
    val category: String? = null,
    val biller: String,
    @SerialName("amount_due") val amountDue: String,
    @SerialName("due_date") val dueDate: String,
)

@Serializable
data class PaymentCandidateDto(
    @SerialName("txn_id") val txnId: String = "",
    @SerialName("txn_date") val txnDate: String = "",
    @Serializable(with = FlexibleDoubleSerializer::class)
    val amount: Double = 0.0,
    val description: String = "",
    val confidence: String = "medium",
    val reason: String = "",
)

@Serializable
data class TxnIdRequest(
    @SerialName("txn_id") val txnId: String,
)

@Serializable
data class CalendarEventDto(
    val date: String = "",
    val type: String = "bill",
    @SerialName("bill_id") val billId: String? = null,
    @SerialName("paycheck_id") val paycheckId: String? = null,
    val title: String = "",
    @Serializable(with = FlexibleDoubleSerializer::class)
    val amount: Double = 0.0,
    val status: String = "",
    @SerialName("bill_type") val billType: String = "bill",
    @SerialName("installment_no") val installmentNo: Int? = null,
    @SerialName("installment_total") val installmentTotal: Int? = null,
    @SerialName("account_id") val accountId: String? = null,
)

@Serializable
data class PaycheckDto(
    val id: String,
    val label: String = "",
    @Serializable(with = FlexibleDoubleSerializer::class)
    val amount: Double = 0.0,
    val cadence: String = "monthly",
    @SerialName("next_date") val nextDate: String = "",
    @SerialName("account_id") val accountId: String? = null,
    @SerialName("is_active") val isActive: Boolean = true,
)

@Serializable
data class PaycheckCreateRequest(
    val label: String,
    val amount: String,
    val cadence: String,
    @SerialName("next_date") val nextDate: String,
)

@Serializable
data class CalendarFeedDto(
    val token: String? = null,
    val url: String? = null,
)

// ── Portfolio analytics (valuation-first) ────────────────────────────────────

@Serializable
data class PortfolioRiskDto(
    @SerialName("volatility_pct") val volatilityPct: Double? = null,
    val sharpe: Double? = null,
    val sortino: Double? = null,
    @SerialName("max_drawdown_pct") val maxDrawdownPct: Double? = null,
    @SerialName("peak_date") val peakDate: String? = null,
    @SerialName("trough_date") val troughDate: String? = null,
    val observations: Int = 0,
)

@Serializable
data class HoldingXirrDto(
    @SerialName("holding_id") val holdingId: String = "",
    val nickname: String = "",
    @SerialName("xirr_pct") val xirrPct: Double? = null,
    val basis: String? = null,
    val reason: String? = null,
)

@Serializable
data class PortfolioCoverageDto(
    @SerialName("snapshot_from") val snapshotFrom: String? = null,
    @SerialName("snapshot_to") val snapshotTo: String? = null,
    @SerialName("snapshot_count") val snapshotCount: Int = 0,
    val notes: List<String> = emptyList(),
)

@Serializable
data class PortfolioPerformanceDto(
    val period: String = "1Y",
    @SerialName("start_date") val startDate: String? = null,
    @SerialName("end_date") val endDate: String? = null,
    @SerialName("twr_pct") val twrPct: Double? = null,
    val risk: PortfolioRiskDto = PortfolioRiskDto(),
    val xirr: List<HoldingXirrDto> = emptyList(),
    val coverage: PortfolioCoverageDto = PortfolioCoverageDto(),
)

@Serializable
data class PortfolioXrayCheckDto(
    val id: String = "",
    val title: String = "",
    val status: String = "ok",
    val value: String = "",
    val detail: String = "",
)

@Serializable
data class PortfolioXrayDto(
    val checks: List<PortfolioXrayCheckDto> = emptyList(),
)

@Serializable
data class AllocationBucketDto(
    val bucket: String = "",
    val label: String = "",
    @SerialName("current_value")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val currentValue: Double = 0.0,
    @SerialName("current_pct") val currentPct: Double = 0.0,
    @SerialName("target_pct") val targetPct: Double? = null,
    @SerialName("drift_pp") val driftPp: Double? = null,
    val status: String = "no_target",
)

@Serializable
data class RebalanceActionDto(
    val bucket: String = "",
    val action: String = "hold",
    @SerialName("amount_inr")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val amountInr: Double = 0.0,
)

@Serializable
data class PortfolioAllocationDto(
    @SerialName("total_value")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val totalValue: Double = 0.0,
    val buckets: List<AllocationBucketDto> = emptyList(),
    @SerialName("rebalance_plan") val rebalancePlan: List<RebalanceActionDto> = emptyList(),
    @SerialName("targets_set") val targetsSet: Boolean = false,
)

@Serializable
data class TargetInputDto(
    val bucket: String,
    @SerialName("target_pct") val targetPct: Double? = null,
)

@Serializable
data class TargetsUpdateRequest(
    val targets: List<TargetInputDto>,
)

// ── Recurring ────────────────────────────────────────────────────────────────

@Serializable
data class RecurringSeriesDto(
    val id: String,
    @SerialName("merchant_label") val merchantLabel: String,
    val direction: String = "expense",
    val kind: String = "OTHER",
    val cadence: String = "monthly",
    val confidence: String = "medium",
    val status: String = "active",
    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("typical_amount")
    val typicalAmount: Double = 0.0,
    @SerialName("amount_varies") val amountVaries: Boolean = false,
    val occurrences: Int = 0,
    @SerialName("months_seen") val monthsSeen: Int = 0,
    @SerialName("median_gap_days") val medianGapDays: Int? = null,
    @SerialName("first_seen") val firstSeen: String? = null,
    @SerialName("last_seen") val lastSeen: String? = null,
    @SerialName("next_expected") val nextExpected: String? = null,
    @SerialName("suggested_category") val suggestedCategory: String? = null,
)

@Serializable
data class RecurringListDto(
    val active: List<RecurringSeriesDto> = emptyList(),
    val candidates: List<RecurringSeriesDto> = emptyList(),
)

@Serializable
data class RecurringVerdictRequest(val status: String)

// ── Investments ──────────────────────────────────────────────────────────────

@Serializable
data class NetWorthPointDto(
    val date: String,
    @SerialName("net_worth")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val netWorth: Double = 0.0,
    @SerialName("net_worth_own")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val netWorthOwn: Double? = null,
    @SerialName("total_assets")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val totalAssets: Double = 0.0,
    @SerialName("total_liabilities")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val totalLiabilities: Double = 0.0,
)

@Serializable
data class TypeSummaryDto(
    @SerialName("holding_type") val holdingType: String,
    val label: String,
    val count: Int = 0,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val invested: Double = 0.0,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val current: Double = 0.0,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val pnl: Double? = null,
    @SerialName("pnl_pct")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val pnlPct: Double? = null,
    @SerialName("tracks_returns") val tracksReturns: Boolean = false,
    @SerialName("last_synced") val lastSynced: String? = null,
    @SerialName("last_synced_at") val lastSyncedAt: String? = null,
)

@Serializable
data class InvestmentHoldingDto(
    val id: String,
    @SerialName("holding_type") val holdingType: String = "",
    val subtype: String? = null,
    val nickname: String = "",
    @SerialName("trading_symbol") val tradingSymbol: String? = null,
    val isin: String? = null,
    @SerialName("investment_code") val investmentCode: String? = null,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val quantity: Double = 0.0,
    @SerialName("average_price")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val averagePrice: Double = 0.0,
    @SerialName("invested_value")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val investedValue: Double = 0.0,
    @SerialName("current_value")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val currentValue: Double? = null,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val pnl: Double? = null,
    @SerialName("pnl_pct")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val pnlPct: Double? = null,
    val broker: String? = null,
    @SerialName("balance_as_of") val balanceAsOf: String? = null,
)

@Serializable
data class PortfolioSummaryDto(
    @SerialName("total_invested")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val totalInvested: Double = 0.0,
    @SerialName("total_current")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val totalCurrent: Double = 0.0,
    @SerialName("total_pnl")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val totalPnl: Double = 0.0,
    @SerialName("total_pnl_pct")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val totalPnlPct: Double = 0.0,
    @SerialName("last_synced") val lastSynced: String? = null,
    @SerialName("last_synced_at") val lastSyncedAt: String? = null,
    @SerialName("by_type") val byType: List<TypeSummaryDto> = emptyList(),
    val holdings: List<InvestmentHoldingDto> = emptyList(),
)

// ── Connections ──────────────────────────────────────────────────────────────

@Serializable
data class ConnectionReadDto(
    val id: String,
    val provider: String,
    @SerialName("external_account") val externalAccount: String? = null,
    val status: String = "active",
    @SerialName("auto_sync") val autoSync: Boolean = true,
    @SerialName("last_synced_at") val lastSyncedAt: String? = null,
    @SerialName("last_error") val lastError: String? = null,
)

@Serializable
data class ProviderCardDto(
    val key: String,
    @SerialName("display_name") val displayName: String,
    val description: String = "",
    val configured: Boolean = false,
    val connections: List<ConnectionReadDto> = emptyList(),
)

@Serializable
data class ConnectionsResponseDto(
    val providers: List<ProviderCardDto> = emptyList(),
)

// ── Settings: Security, Statement Secrets & Category Rules ───────────────────

@Serializable
data class ChangePasswordRequest(
    @SerialName("current_password") val currentPassword: String,
    @SerialName("new_password") val newPassword: String,
)

@Serializable
data class AutoSyncUpdateRequest(
    @SerialName("auto_sync") val autoSync: Boolean,
)

@Serializable
data class StatementSecretsStatusDto(
    @SerialName("dob_set") val hasDob: Boolean = false,
    @SerialName("overrides_count") val overridesCount: Int = 0,
)

@Serializable
data class DobRequest(
    val dob: String,
)

@Serializable
data class CategoryRuleDto(
    val id: String,
    @SerialName("person_id") val personId: String? = null,
    val source: String = "user",
    val pattern: String,
    @SerialName("pattern_type") val patternType: String = "contains",
    @SerialName("merchant_clean") val merchantClean: String? = null,
    val category: String,
    val subcategory: String? = null,
    @SerialName("amount_min") val amountMin: String? = null,
    @SerialName("amount_max") val amountMax: String? = null,
    @SerialName("amount_exact") val amountExact: String? = null,
    val priority: Int = 0,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("hit_count") val hitCount: Int = 0,
)

@Serializable
data class CategoryRuleCreateRequest(
    val pattern: String,
    @SerialName("pattern_type") val patternType: String = "contains",
    @SerialName("merchant_clean") val merchantClean: String? = null,
    val category: String,
    @SerialName("amount_min") val amountMin: String? = null,
    @SerialName("amount_max") val amountMax: String? = null,
)

@Serializable
data class ApplyCategorizationResultDto(
    @SerialName("rules_applied") val rulesApplied: Int = 0,
    @SerialName("llm_applied") val llmApplied: Int = 0,
    @SerialName("total_updated") val totalUpdated: Int = 0,
    @SerialName("llm_skipped_reason") val llmSkippedReason: String? = null,
)

// ── SMS ingest ──────────────────────────────────────────────────────────────

@Serializable
data class SmsTokenDto(val token: String)

@Serializable
data class SmsSenderPatternDto(
    val pattern: String,
    val provider: String = "",
    val kind: String = "bank",
)

@Serializable
data class SmsSendersDto(val senders: List<SmsSenderPatternDto> = emptyList())

@Serializable
data class SmsIngestRequest(
    val body: String,
    val sender: String,
    @SerialName("received_at") val receivedAt: String,
)

@Serializable
data class SmsIngestResultDto(
    val status: String = "skipped",
    val id: String? = null,
)

@Serializable
data class IngestEventDto(
    val id: String,
    val channel: String = "sms",
    val sender: String = "",
    val subject: String? = null,
    @SerialName("raw_body") val rawBody: String? = null,
    val status: String = "",
    val reason: String? = null,
    @SerialName("received_at") val receivedAt: String? = null,
)

@Serializable
data class ConnectorStatusDto(
    val configured: Boolean = false,
    @SerialName("token_connected") val tokenConnected: Boolean = false,
    @SerialName("holdings_count") val holdingsCount: Int = 0,
    @SerialName("pan_masked") val panMasked: String? = null,
    @SerialName("last_synced_at") val lastSyncedAt: String? = null,
)

@Serializable
data class ZerodhaLoginUrlDto(
    val url: String,
)

// ── #8 Duplicate Merge Review Queue ──────────────────────────────────────────

@Serializable
data class DuplicatePairDto(
    val id: String,
    val keep: TransactionDto,
    val drop: TransactionDto,
    val confidence: String = "medium",
    val reason: String = "",
    @SerialName("amount_diff")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val amountDiff: Double = 0.0,
    @SerialName("date_diff_days") val dateDiffDays: Int = 0,
)

@Serializable
data class MergeTransactionRequest(
    @SerialName("drop_id") val dropId: String,
)

@Serializable
data class DismissDuplicateRequest(
    @SerialName("txn_a_id") val txnAId: String,
    @SerialName("txn_b_id") val txnBId: String,
)

// ── #9 Invite Codes & Global Signup Toggle ───────────────────────────────────

@Serializable
data class InviteCodeDto(
    val id: String,
    @SerialName("code_prefix") val codePrefix: String,
    val label: String? = null,
    @SerialName("max_uses") val maxUses: Int = 5,
    @SerialName("use_count") val useCount: Int = 0,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("revoked_at") val revokedAt: String? = null,
    @SerialName("created_at") val createdAt: String = "",
    val status: String = "active",
)

@Serializable
data class InviteCodeCreatedDto(
    val id: String,
    @SerialName("code_prefix") val codePrefix: String,
    val label: String? = null,
    @SerialName("max_uses") val maxUses: Int = 5,
    @SerialName("use_count") val useCount: Int = 0,
    @SerialName("expires_at") val expiresAt: String? = null,
    val status: String = "active",
    val code: String = "",
)

@Serializable
data class InviteCodeCreateRequest(
    val label: String? = null,
    @SerialName("max_uses") val maxUses: Int = 5,
    @SerialName("expires_in_days") val expiresInDays: Int? = 7,
)

@Serializable
data class SignupSettingsDto(
    @SerialName("signups_enabled") val signupsEnabled: Boolean = true,
    @SerialName("env_code_configured") val envCodeConfigured: Boolean = false,
)

@Serializable
data class SignupSettingsUpdateRequest(
    @SerialName("signups_enabled") val signupsEnabled: Boolean,
)

@Serializable
data class AppearanceSettingsDto(
    @SerialName("theme_switching_enabled") val themeSwitchingEnabled: Boolean = true,
)

@Serializable
data class AppearanceSettingsUpdateRequest(
    @SerialName("theme_switching_enabled") val themeSwitchingEnabled: Boolean,
)

// ── #10 Full Data Export & Import (ZIP) ──────────────────────────────────────

@Serializable
data class ImportBackupResultDto(
    @SerialName("accounts_imported") val accountsImported: Int = 0,
    @SerialName("investments_imported") val investmentsImported: Int = 0,
    @SerialName("transactions_imported") val transactionsImported: Int = 0,
    @SerialName("transactions_skipped") val transactionsSkipped: Int = 0,
    @SerialName("bills_imported") val billsImported: Int = 0,
    @SerialName("rules_imported") val rulesImported: Int = 0,
)

// ── #11 Category Rule Dry-Run Preview ────────────────────────────────────────

@Serializable
data class RulePreviewRequest(
    val pattern: String,
    @SerialName("pattern_type") val patternType: String = "contains",
    @SerialName("merchant_clean") val merchantClean: String? = null,
    @SerialName("amount_min") val amountMin: String? = null,
    @SerialName("amount_max") val amountMax: String? = null,
    val limit: Int = 10,
)

@Serializable
data class RulePreviewSampleDto(
    val id: String,
    @SerialName("txn_date") val txnDate: String,
    @SerialName("description_raw") val descriptionRaw: String,
    @SerialName("merchant_clean") val merchantClean: String? = null,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val amount: Double = 0.0,
    @SerialName("current_category") val currentCategory: String? = null,
)

@Serializable
data class RulePreviewResultDto(
    @SerialName("match_count") val matchCount: Int = 0,
    val samples: List<RulePreviewSampleDto> = emptyList(),
)

@Serializable
data class InsightDto(
    val id: String,
    @SerialName("insight_type") val insightType: String,
    val priority: String = "medium",
    val status: String = "open",
    val title: String,
    val body: String,
    @SerialName("dedup_key") val dedupKey: String = "",
    val payload: JsonObject = JsonObject(emptyMap()),
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("acknowledged_at") val acknowledgedAt: String? = null,
)

@Serializable
data class SparklinePointDto(
    val date: String,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val value: Double = 0.0,
)

@Serializable
data class CustomCategoryDto(
    val id: String,
    val name: String,
)

@Serializable
data class TagDto(
    val id: String,
    val name: String,
    val color: String? = null,
)

@Serializable
data class AttachmentDto(
    val id: String,
    val filename: String = "",
    @SerialName("content_type") val contentType: String? = null,
)
