package com.finsure.mobile.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.math.BigDecimal
import java.time.LocalDate

@Serializable
data class CsvPreviewDto(
    val headers: List<String> = emptyList(),
    @SerialName("suggested_mapping") val suggestedMapping: Map<String, String?> = emptyMap(),
    @SerialName("date_format") val dateFormat: String = "YYYY-MM-DD",
    @SerialName("amount_mode") val amountMode: String = "signed",
    @SerialName("row_count") val rowCount: Int = 0,
    @SerialName("sample_rows") val sampleRows: List<Map<String, String>> = emptyList(),
    @SerialName("ai_used") val aiUsed: Boolean = false,
    @SerialName("ai_message") val aiMessage: String? = null,
)

@Serializable
data class CsvParsedRowDto(
    val line: Int? = null,
    @SerialName("txn_date") val txnDate: String = "",
    val amount: String = "",
    val description: String = "",
    val merchant: String? = null,
    val category: String? = null,
    val notes: String? = null,
)

@Serializable
data class CsvParseErrorDto(
    val line: Int? = null,
    val error: String = "",
    val raw: Map<String, String> = emptyMap(),
)

@Serializable
data class CsvParseResultDto(
    val rows: List<CsvParsedRowDto> = emptyList(),
    val errors: List<CsvParseErrorDto> = emptyList(),
) {
    fun review(mapping: CsvMapping): List<CsvReviewRow> {
        val good = rows.map { row ->
            CsvReviewRow(
                CsvRow(row.txnDate, row.amount, row.description, row.merchant.orEmpty(), row.category.orEmpty(), row.notes.orEmpty(), row.line),
            )
        }
        val bad = errors.map { err ->
            fun col(key: String) = mapping.columns[key]?.let { err.raw[it] }.orEmpty()
            val amount = if (mapping.mode == "debit_credit") {
                debitCreditAmount(col("debit"), col("credit")).ifBlank { col("amount") }
            } else {
                col("amount")
            }
            CsvReviewRow(
                CsvRow(col("date"), amount, col("description"), col("merchant"), col("category"), col("notes"), err.line),
                parseError = err.error,
                skip = true,
            )
        }
        return (good + bad).sortedBy { it.row.line ?: Int.MAX_VALUE }
    }
}

@Serializable
data class CsvParseRequest(
    @SerialName("csv_text") val csvText: String,
    val mapping: Map<String, String>,
    @SerialName("date_format") val dateFormat: String,
    @SerialName("amount_mode") val amountMode: String,
)

@Serializable
data class CsvCommitRow(
    @SerialName("txn_date") val txnDate: String,
    val amount: String,
    val description: String,
    val merchant: String? = null,
    val category: String? = null,
    val notes: String? = null,
)

@Serializable
data class CsvCommitRequest(
    @SerialName("account_id") val accountId: String,
    val rows: List<CsvCommitRow>,
)

@Serializable
data class CsvCommitResultDto(
    val inserted: Int = 0,
    val skipped: Int = 0,
)

data class CsvRow(
    val date: String,
    val amount: String,
    val description: String,
    val merchant: String = "",
    val category: String = "",
    val notes: String = "",
    val line: Int? = null,
)

data class CsvReviewRow(
    val row: CsvRow,
    val parseError: String? = null,
    val skip: Boolean = false,
) {
    val error: String?
        get() = when {
            skip -> null
            row.description.isBlank() -> "Description is required"
            runCatching { LocalDate.parse(row.date) }.isFailure -> "Use a real date as YYYY-MM-DD"
            else -> amountError(row.amount)
        }
}

data class CsvMapping(
    val columns: Map<String, String>,
    val dateFormat: String,
    val mode: String,
) {
    val active: Map<String, String>
        get() {
            val keys = if (mode == "debit_credit") {
                listOf("date", "description", "debit", "credit", "merchant", "category", "notes")
            } else {
                listOf("date", "description", "amount", "merchant", "category", "notes")
            }
            return keys.mapNotNull { key -> columns[key]?.takeIf { it.isNotBlank() }?.let { key to it } }.toMap()
        }

    val error: String?
        get() {
            val required = if (mode == "debit_credit") listOf("date", "description", "debit", "credit")
            else listOf("date", "description", "amount")
            if (required.any { columns[it].isNullOrBlank() }) return "Map the required columns"
            val used = active.values
            if (used.size != used.toSet().size) return "Each field needs its own column"
            return null
        }

    companion object {
        fun from(preview: CsvPreviewDto) = CsvMapping(
            columns = preview.suggestedMapping.mapNotNull { (key, value) -> value?.let { key to it } }.toMap(),
            dateFormat = preview.dateFormat,
            mode = preview.amountMode,
        )
    }
}

@Serializable
data class CsvProfileDto(
    val id: String,
    val name: String,
    val mapping: Map<String, String?> = emptyMap(),
    @SerialName("date_format") val dateFormat: String = "YYYY-MM-DD",
    @SerialName("amount_mode") val amountMode: String = "signed",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
)

@Serializable
data class CsvProfileRequest(
    val name: String,
    val mapping: Map<String, String?>,
    @SerialName("date_format") val dateFormat: String,
    @SerialName("amount_mode") val amountMode: String,
)

@Serializable
data class MerchantDto(
    val id: String,
    @SerialName("person_id") val personId: String? = null,
    @SerialName("canonical_name") val canonicalName: String,
    @SerialName("default_category") val defaultCategory: String? = null,
    val aliases: List<String> = emptyList(),
)

data class MerchantWrite(
    val canonicalName: String,
    val aliases: List<String>,
    val defaultCategory: String?,
)

@Serializable
data class MerchantMatches(
    val items: List<TransactionDto> = emptyList(),
    val total: Int = 0,
) {
    fun selection(ids: Set<String>): MerchantSelection? {
        if (ids.isEmpty() || ids.size > 200) return null
        val visible = items.map { it.id }.toSet()
        if (!visible.containsAll(ids)) return null
        return MerchantSelection(ids.toList())
    }
}

@Serializable
data class MerchantSelection(val ids: List<String>)

@Serializable
data class MerchantApplied(val updated: Int = 0)

@Serializable
data class CustomCategoryWrite(val name: String)

private val AMOUNT = Regex("""^-?\d+(\.\d{1,4})?$""")
private val ZERO_AMOUNT = setOf("", "0", "0.0", "0.00", "0.000", "0.0000")

fun debitCreditAmount(debit: String, credit: String): String {
    val debitText = debit.trim()
    val creditText = credit.trim()
    val debitSet = debitText !in ZERO_AMOUNT
    val creditSet = creditText !in ZERO_AMOUNT
    if (debitSet == creditSet) return ""
    val raw = if (debitSet) debitText else creditText
    if (!AMOUNT.matches(raw)) return ""
    val value = raw.toBigDecimalOrNull() ?: return ""
    if (value.compareTo(BigDecimal.ZERO) == 0) return ""
    val signed = if (debitSet) value.abs().negate() else value.abs()
    return signed.stripTrailingZeros().toPlainString()
}

private fun amountError(raw: String): String? {
    val text = raw.trim()
    if (!AMOUNT.matches(text)) return "Enter a signed amount"
    val value = text.toBigDecimalOrNull() ?: return "Enter a signed amount"
    if (value.compareTo(BigDecimal.ZERO) == 0) return "Amount cannot be zero"
    if (value.abs() >= BigDecimal("100000000000000")) return "Amount is too large"
    return null
}
