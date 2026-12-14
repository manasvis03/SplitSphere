package com.example.splitsphere.domain.split

import com.example.splitsphere.data.local.entity.ExpenseItem
import com.example.splitsphere.domain.model.ParsedReceiptItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ItemizedSplitAllocatorTest {

    @Test
    fun `convertParsedItemsToExpenseItems converts quantities and prices correctly`() {
        val parsedItems = listOf(
            ParsedReceiptItem(id = "i1", name = "Burger", price = 12.0, quantity = 2),
            ParsedReceiptItem(id = "i2", name = "Fries", price = 4.50, quantity = 1)
        )

        val expenseItems = ItemizedSplitAllocator.convertParsedItemsToExpenseItems("exp1", parsedItems)

        assertEquals(2, expenseItems.size)
        assertEquals("Burger (2x)", expenseItems[0].name)
        assertEquals(24.0, expenseItems[0].price, 0.01)
        assertEquals("Fries", expenseItems[1].name)
        assertEquals(4.50, expenseItems[1].price, 0.01)
    }

    @Test
    fun `dynamic assignment operations update member lists correctly`() {
        val items = listOf(
            ExpenseItem(id = "i1", expenseId = "e1", name = "Pizza", price = 20.0, assignedMemberIds = emptyList()),
            ExpenseItem(id = "i2", expenseId = "e1", name = "Soda", price = 5.0, assignedMemberIds = listOf("m1"))
        )

        // Assign member m1 to i1
        val items1 = ItemizedSplitAllocator.assignMemberToItem(items, "i1", "m1")
        assertTrue(items1.find { it.id == "i1" }?.assignedMemberIds?.contains("m1") == true)

        // Toggle member m2 on i1 -> should now contain m1 and m2
        val items2 = ItemizedSplitAllocator.toggleMemberAssignment(items1, "i1", "m2")
        val i1Members = items2.find { it.id == "i1" }?.assignedMemberIds ?: emptyList()
        assertEquals(2, i1Members.size)
        assertTrue(i1Members.contains("m1"))
        assertTrue(i1Members.contains("m2"))

        // Unassign m1 from i1
        val items3 = ItemizedSplitAllocator.unassignMemberFromItem(items2, "i1", "m1")
        assertFalse(items3.find { it.id == "i1" }?.assignedMemberIds?.contains("m1") == true)

        // Assign all members (m1, m2, m3) to i2
        val items4 = ItemizedSplitAllocator.assignAllMembersToItem(items3, "i2", listOf("m1", "m2", "m3"))
        assertEquals(3, items4.find { it.id == "i2" }?.assignedMemberIds?.size)

        // Clear assignments from i2
        val items5 = ItemizedSplitAllocator.clearMemberAssignmentsFromItem(items4, "i2")
        assertTrue(items5.find { it.id == "i2" }?.assignedMemberIds?.isEmpty() == true)
    }

    @Test
    fun `add, remove, and update item operations work dynamically`() {
        var items = listOf(
            ExpenseItem(id = "i1", expenseId = "e1", name = "Salad", price = 10.0)
        )

        val newItem = ExpenseItem(id = "i2", expenseId = "e1", name = "Steak", price = 30.0)
        items = ItemizedSplitAllocator.addItem(items, newItem)
        assertEquals(2, items.size)

        val updatedItem = newItem.copy(price = 35.0)
        items = ItemizedSplitAllocator.updateItem(items, updatedItem)
        assertEquals(35.0, items.find { it.id == "i2" }?.price ?: 0.0, 0.01)

        items = ItemizedSplitAllocator.removeItem(items, "i1")
        assertEquals(1, items.size)
        assertEquals("i2", items[0].id)
    }

    @Test
    fun `calculateItemizedSplits with proportional tax and tip splits correctly`() {
        val items = listOf(
            ExpenseItem(id = "i1", expenseId = "e1", name = "Steak", price = 60.0, assignedMemberIds = listOf("m1")),
            ExpenseItem(id = "i2", expenseId = "e1", name = "Pasta", price = 40.0, assignedMemberIds = listOf("m2"))
        )
        val memberIds = listOf("m1", "m2")

        // Subtotal = 100.0, Tax = 10.0, Tip = 20.0, Total = 130.0
        // m1 has 60% of subtotal -> tax: 6.0, tip: 12.0 -> total: 78.0
        // m2 has 40% of subtotal -> tax: 4.0, tip: 8.0  -> total: 52.0
        val result = ItemizedSplitAllocator.calculateItemizedSplits(
            expenseId = "e1",
            items = items,
            allMemberIds = memberIds,
            taxAmount = 10.0,
            tipAmount = 20.0,
            splitMode = TaxTipSplitMode.PROPORTIONAL
        )

        assertEquals(130.0, result.totalAmount, 0.01)
        assertEquals(100.0, result.itemsSubtotal, 0.01)
        assertEquals(2, result.splits.size)

        val m1Split = result.splits.find { it.memberId == "m1" }
        assertEquals(78.0, m1Split?.amount ?: 0.0, 0.01)

        val m2Split = result.splits.find { it.memberId == "m2" }
        assertEquals(52.0, m2Split?.amount ?: 0.0, 0.01)

        val totalSplits = result.splits.sumOf { it.amount }
        assertEquals(130.0, totalSplits, 0.01)
    }

    @Test
    fun `calculateItemizedSplits with shared item and penny rounding`() {
        val items = listOf(
            ExpenseItem(id = "i1", expenseId = "e1", name = "Pizza", price = 20.0, assignedMemberIds = listOf("m1", "m2", "m3"))
        )
        val memberIds = listOf("m1", "m2", "m3")

        // Total 20.0 divided by 3 = 6.67, 6.67, 6.66
        val result = ItemizedSplitAllocator.calculateItemizedSplits(
            expenseId = "e1",
            items = items,
            allMemberIds = memberIds,
            taxAmount = 0.0,
            tipAmount = 0.0
        )

        assertEquals(20.0, result.totalAmount, 0.01)
        val totalSplits = result.splits.sumOf { it.amount }
        assertEquals(20.0, totalSplits, 0.01)
    }

    @Test
    fun `calculateItemizedSplits with equal tax and tip split mode`() {
        val items = listOf(
            ExpenseItem(id = "i1", expenseId = "e1", name = "Luxury Dish", price = 90.0, assignedMemberIds = listOf("m1")),
            ExpenseItem(id = "i2", expenseId = "e1", name = "Side Salad", price = 10.0, assignedMemberIds = listOf("m2"))
        )
        val memberIds = listOf("m1", "m2")

        // Subtotal = 100.0, Tax = 10.0 split equally (5.0 each)
        val result = ItemizedSplitAllocator.calculateItemizedSplits(
            expenseId = "e1",
            items = items,
            allMemberIds = memberIds,
            taxAmount = 10.0,
            tipAmount = 0.0,
            splitMode = TaxTipSplitMode.EQUAL
        )

        assertEquals(110.0, result.totalAmount, 0.01)
        val m1Split = result.splits.find { it.memberId == "m1" }
        assertEquals(95.0, m1Split?.amount ?: 0.0, 0.01) // 90 + 5

        val m2Split = result.splits.find { it.memberId == "m2" }
        assertEquals(15.0, m2Split?.amount ?: 0.0, 0.01) // 10 + 5
    }
}
