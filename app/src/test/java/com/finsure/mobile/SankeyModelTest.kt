package com.finsure.mobile

import com.finsure.mobile.core.report.buildSankeyModel
import com.finsure.mobile.data.model.CategorySpendDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SankeyModelTest {

    private fun cat(category: String, total: Double) = CategorySpendDto(category = category, total = total)

    @Test
    fun balancesIncomeSpendingAndSaved() {
        val model = buildSankeyModel(
            listOf(cat("Salary", 120000.0)),
            listOf(cat("Rent", 45000.0)),
            totalIncome = 120000.0,
            totalSpend = 45000.0,
        )
        assertEquals(120000.0, model.totalFlow, 0.01)
        assertEquals(75000.0, model.saved, 0.01)
        assertEquals(0.0, model.deficit, 0.01)
        assertEquals(120000.0, model.left.sumOf { it.value }, 0.01)
        assertEquals(120000.0, model.right.sumOf { it.value }, 0.01)
        assertNotNull(model.right.firstOrNull { it.kind == "saved" && it.label == "Saved" })
    }

    @Test
    fun addsFromSavingsWhenSpendingExceedsIncome() {
        val model = buildSankeyModel(
            listOf(cat("Salary", 10000.0)),
            listOf(cat("Rent", 15000.0)),
            totalIncome = 10000.0,
            totalSpend = 15000.0,
        )
        assertEquals(15000.0, model.totalFlow, 0.01)
        assertEquals(5000.0, model.deficit, 0.01)
        val deficit = model.left.firstOrNull { it.kind == "deficit" }
        assertNotNull(deficit)
        assertEquals("From Savings", deficit?.label)
        assertEquals(15000.0, model.left.sumOf { it.value }, 0.01)
        assertEquals(15000.0, model.right.sumOf { it.value }, 0.01)
    }

    @Test
    fun foldsExtraCategoriesIntoOtherBucket() {
        val expenses = listOf(
            cat("A", 60.0), cat("B", 50.0), cat("C", 40.0),
            cat("D", 30.0), cat("E", 20.0), cat("F", 15.0), cat("G", 5.0),
        )
        val model = buildSankeyModel(listOf(cat("Salary", 1000.0)), expenses, 1000.0, 220.0)
        assertEquals(5, model.right.count { it.kind == "expense" })
        val other = model.right.firstOrNull { it.kind == "other-spend" }
        assertNotNull(other)
        assertEquals("Other Spend", other?.label)
        assertEquals(20.0, other?.value ?: 0.0, 0.01)
        assertEquals(1000.0, model.right.sumOf { it.value }, 0.01)
    }

    @Test
    fun mergesDuplicateCategoriesIgnoringCaseAndDropsZeros() {
        val model = buildSankeyModel(
            listOf(cat("Salary", 100.0), cat("salary", 25.0), cat("Bonus", 0.0), cat("Gift", -4.0)),
            listOf(cat("Rent", 30.0), cat("rent", 10.0)),
            totalIncome = 125.0,
            totalSpend = 40.0,
        )
        assertEquals(1, model.left.size)
        assertEquals("Salary", model.left.first().label)
        assertEquals(125.0, model.left.first().value, 0.01)
        assertEquals(40.0, model.right.first().value, 0.01)
    }

    @Test
    fun handlesFallbacksAndEmptyModel() {
        val fallback = buildSankeyModel(emptyList(), emptyList(), 5000.0, 0.0)
        assertEquals("Income", fallback.left.first().label)
        assertEquals(5000.0, fallback.left.first().value, 0.01)
        assertEquals(5000.0, fallback.right.first().value, 0.01)

        val empty = buildSankeyModel(emptyList(), emptyList(), 0.0, 0.0)
        assertTrue(empty.isEmpty)
        assertFalse(empty.left.isNotEmpty())
        assertEquals(0.0, empty.sharePct(100.0), 0.01)
    }
}
