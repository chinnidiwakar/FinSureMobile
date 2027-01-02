package com.finsure.mobile.core.report

import com.finsure.mobile.data.model.CategorySpendDto

internal const val SANKEY_TOP_N = 5

internal data class SankeyNodeModel(
    val label: String,
    val value: Double,
    val kind: String,
) {
    val key: String get() = "$kind:${label.lowercase()}"
    val isStructural: Boolean get() = kind != "income" && kind != "expense"
}

internal data class SankeyFlowModel(
    val left: List<SankeyNodeModel> = emptyList(),
    val right: List<SankeyNodeModel> = emptyList(),
    val totalFlow: Double = 0.0,
    val saved: Double = 0.0,
    val deficit: Double = 0.0,
) {
    val totalIncome: Double get() = left.filter { it.kind != "deficit" }.sumOf { it.value }
    val isEmpty: Boolean get() = totalFlow <= 0.0
    fun sharePct(value: Double): Double = if (totalFlow > 0.0) (value / totalFlow) * 100.0 else 0.0
}

private data class AggregatedCategory(val label: String, val value: Double)

private fun aggregateCategories(categories: List<CategorySpendDto>): List<AggregatedCategory> {
    val merged = linkedMapOf<String, AggregatedCategory>()
    categories.forEach { row ->
        val label = row.category.trim().ifBlank { "Uncategorized" }
        val value = row.total.coerceAtLeast(0.0)
        if (value <= 0.0) return@forEach
        val key = label.lowercase()
        val existing = merged[key]
        if (existing != null) {
            merged[key] = existing.copy(value = existing.value + value)
        } else {
            merged[key] = AggregatedCategory(label, value)
        }
    }
    return merged.values.sortedWith(
        compareByDescending<AggregatedCategory> { it.value }.thenBy { it.label.lowercase() }
    )
}

private data class SideSpec(
    val kind: String,
    val otherKind: String,
    val otherLabel: String,
    val fallbackLabel: String,
)

private fun buildSideNodes(
    items: List<AggregatedCategory>,
    total: Double,
    spec: SideSpec,
): List<SankeyNodeModel> {
    if (total <= 0.0) return emptyList()
    if (items.isEmpty()) {
        return listOf(SankeyNodeModel(label = spec.fallbackLabel, value = total, kind = spec.kind))
    }
    val top = items.take(SANKEY_TOP_N)
    var topSum = top.sumOf { it.value }
    var nodes = top.map { SankeyNodeModel(label = it.label, value = it.value, kind = spec.kind) }
    if (topSum > total) {
        val ratio = total / topSum
        nodes = nodes.map { it.copy(value = it.value * ratio) }
        topSum = total
    }
    val residual = total - topSum
    if (residual > 0.01) {
        nodes = nodes + SankeyNodeModel(label = spec.otherLabel, value = residual, kind = spec.otherKind)
    }
    return nodes
}

/**
 * Pure Sankey model: top-5 categories + explicit Other bucket on each side,
 * plus Saved / From Savings so both sides always carry the same total flow.
 */
internal fun buildSankeyModel(
    incomeCategories: List<CategorySpendDto>,
    expenseCategories: List<CategorySpendDto>,
    totalIncome: Double,
    totalSpend: Double,
): SankeyFlowModel {
    val incomeItems = aggregateCategories(incomeCategories)
    val expenseItems = aggregateCategories(expenseCategories)
    val reportedIncome = totalIncome.coerceAtLeast(0.0)
    val reportedSpend = totalSpend.coerceAtLeast(0.0)
    val incomeTotal = if (reportedIncome > 0.0) reportedIncome else incomeItems.sumOf { it.value }
    val spendTotal = if (reportedSpend > 0.0) reportedSpend else expenseItems.sumOf { it.value }
    val totalFlow = maxOf(incomeTotal, spendTotal)
    if (totalFlow <= 0.0) return SankeyFlowModel()

    val left = buildSideNodes(
        incomeItems,
        incomeTotal,
        SideSpec(kind = "income", otherKind = "other-income", otherLabel = "Other Income", fallbackLabel = "Income"),
    ).toMutableList()
    val right = buildSideNodes(
        expenseItems,
        spendTotal,
        SideSpec(kind = "expense", otherKind = "other-spend", otherLabel = "Other Spend", fallbackLabel = "Spending"),
    ).toMutableList()

    val saved = (incomeTotal - spendTotal).coerceAtLeast(0.0)
    val deficit = (spendTotal - incomeTotal).coerceAtLeast(0.0)
    if (saved > 0.01) {
        right += SankeyNodeModel(label = "Saved", value = saved, kind = "saved")
    }
    if (deficit > 0.01) {
        left += SankeyNodeModel(label = "From Savings", value = deficit, kind = "deficit")
    }

    return SankeyFlowModel(
        left = left,
        right = right,
        totalFlow = totalFlow,
        saved = saved,
        deficit = deficit,
    )
}
