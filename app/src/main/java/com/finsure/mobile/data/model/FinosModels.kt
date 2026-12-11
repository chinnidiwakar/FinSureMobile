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
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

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
)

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
data class HoldingDto(
    val id: String,
    val nickname: String,
    val institution: String? = null,
    @SerialName("holding_type") val holdingType: String = "savings",
    @SerialName("is_asset") val isAsset: Boolean = true,
    @SerialName("current_balance")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val currentBalance: Double = 0.0,
    @SerialName("balance_as_of") val balanceAsOf: String? = null,
    @SerialName("account_mask") val accountMask: String? = null,
)

@Serializable
data class TransactionDto(
    val id: String,
    @SerialName("txn_date") val txnDate: String,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val amount: Double = 0.0,
    val description: String = "",
    val merchant: String? = null,
    val category: String? = null,
    @SerialName("txn_type") val txnType: String = "debit",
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
)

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
)

@Serializable
data class BillDto(
    val id: String,
    val kind: String = "utility",
    val biller: String,
    @SerialName("amount_due")
    @Serializable(with = FlexibleDoubleSerializer::class)
    val amountDue: Double = 0.0,
    @SerialName("due_date") val dueDate: String = "",
    @SerialName("display_status") val displayStatus: String = "upcoming",
    @SerialName("days_until_due") val daysUntilDue: Int = 0,
)

@Serializable
data class RecurringSeriesDto(
    val id: String,
    @SerialName("merchant_label") val merchantLabel: String,
    val kind: String = "subscription",
    val cadence: String = "monthly",
    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("typical_amount")
    val typicalAmount: Double = 0.0,
    @SerialName("next_expected") val nextExpected: String? = null,
)

@Serializable
data class RecurringListDto(
    val active: List<RecurringSeriesDto> = emptyList(),
    val candidates: List<RecurringSeriesDto> = emptyList(),
)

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
