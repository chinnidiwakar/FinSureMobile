package com.finsure.mobile.feature.settings

import com.finsure.mobile.data.model.CsvCommitRequest
import com.finsure.mobile.data.model.CsvCommitRow
import com.finsure.mobile.data.model.CsvReviewRow
import java.time.LocalDate

fun validWindow(fromDate: String, toDate: String): Boolean {
    val from = fromDate.trim().takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() ?: return false }
    val to = toDate.trim().takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() ?: return false }
    return from == null || to == null || !from.isAfter(to)
}

fun commitRequest(accountId: String, rows: List<CsvReviewRow>): CsvCommitRequest? {
    if (accountId.isBlank()) return null
    val chosen = rows.filterNot { it.skip }
    if (chosen.isEmpty() || chosen.any { it.error != null }) return null
    return CsvCommitRequest(
        accountId = accountId,
        rows = chosen.map { item ->
            CsvCommitRow(
                txnDate = item.row.date.trim(),
                amount = item.row.amount.trim(),
                description = item.row.description.trim(),
                merchant = item.row.merchant.trim().takeIf { it.isNotEmpty() },
                category = item.row.category.trim().takeIf { it.isNotEmpty() },
                notes = item.row.notes.trim().takeIf { it.isNotEmpty() },
            )
        },
    )
}
