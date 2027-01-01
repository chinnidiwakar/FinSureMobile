package com.finsure.mobile.feature.transactions

import com.finsure.mobile.data.model.ReplaceSplitsRequest
import com.finsure.mobile.data.model.SplitWrite
import java.math.BigDecimal
import kotlin.math.abs

data class SplitDraft(
    val amount: String,
    val category: String,
    val notes: String = "",
    val subcategory: String = "",
)

fun List<SplitDraft>.splitRequest(total: Double): ReplaceSplitsRequest? {
    if (size < 2) return null
    val amounts = map { draft ->
        val value = draft.amount.trim().toBigDecimalOrNull() ?: return null
        if (value <= BigDecimal.ZERO || draft.category.isBlank()) return null
        value
    }
    val sum = amounts.fold(BigDecimal.ZERO, BigDecimal::add)
    val expected = abs(total).toBigDecimal()
    if (sum.compareTo(expected) != 0) return null
    return ReplaceSplitsRequest(
        splits = map { draft ->
            SplitWrite(
                amount = draft.amount.trim(),
                category = draft.category.trim(),
                subcategory = draft.subcategory.trim().takeIf { it.isNotEmpty() },
                notes = draft.notes.trim().takeIf { it.isNotEmpty() },
            )
        },
    )
}
