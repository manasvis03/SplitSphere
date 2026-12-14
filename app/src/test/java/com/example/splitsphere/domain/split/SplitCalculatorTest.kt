package com.example.splitsphere.domain.split

import com.example.splitsphere.data.local.entity.ExpenseItem
import org.junit.Assert.assertEquals
import org.junit.Test

class SplitCalculatorTest {

    @Test
    fun `test calculateEqualSplits with exact division`() {
        val splits = SplitCalculator.calculateEqualSplits("e1", 90.0, listOf("m1", "m2", "m3"))
        assertEquals(3, splits.size)
        assertEquals(30.0, splits[0].amount, 0.01)
        assertEquals(30.0, splits[1].amount, 0.01)
        assertEquals(30.0, splits[2].amount, 0.01)
    }

    @Test
    fun `test calculateEqualSplits handles penny rounding`() {
        val splits = SplitCalculator.calculateEqualSplits("e1", 10.0, listOf("m1", "m2", "m3"))
        assertEquals(3, splits.size)
        val total = splits.sumOf { it.amount }
        assertEquals(10.0, total, 0.01)
    }

    @Test
    fun `test calculatePercentageSplits`() {
        val percentages = mapOf("m1" to 60.0, "m2" to 40.0)
        val splits = SplitCalculator.calculatePercentageSplits("e1", 200.0, percentages)
        assertEquals(2, splits.size)
        assertEquals(120.0, splits.find { it.memberId == "m1" }?.amount ?: 0.0, 0.01)
        assertEquals(80.0, splits.find { it.memberId == "m2" }?.amount ?: 0.0, 0.01)
    }

    @Test
    fun `test calculateSharesSplits`() {
        val shares = mapOf("m1" to 2.0, "m2" to 1.0)
        val splits = SplitCalculator.calculateSharesSplits("e1", 150.0, shares)
        assertEquals(2, splits.size)
        assertEquals(100.0, splits.find { it.memberId == "m1" }?.amount ?: 0.0, 0.01)
        assertEquals(50.0, splits.find { it.memberId == "m2" }?.amount ?: 0.0, 0.01)
    }

    @Test
    fun `test calculateItemizedSplits`() {
        val items = listOf(
            ExpenseItem(id = "i1", expenseId = "e1", name = "Pizza", price = 20.0, assignedMemberIds = listOf("m1", "m2")),
            ExpenseItem(id = "i2", expenseId = "e1", name = "Soda", price = 5.0, assignedMemberIds = listOf("m2"))
        )
        val splits = SplitCalculator.calculateItemizedSplits("e1", items, listOf("m1", "m2"))

        assertEquals(10.0, splits.find { it.memberId == "m1" }?.amount ?: 0.0, 0.01)
        assertEquals(15.0, splits.find { it.memberId == "m2" }?.amount ?: 0.0, 0.01)
    }
}
