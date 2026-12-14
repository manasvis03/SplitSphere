package com.example.splitsphere.domain.split

import com.example.splitsphere.data.local.entity.ExpenseItem
import com.example.splitsphere.data.local.entity.ExpenseSplit
import com.example.splitsphere.domain.model.ParsedReceiptItem
import kotlin.math.roundToLong

enum class TaxTipSplitMode {
    PROPORTIONAL,
    EQUAL
}

data class MemberBreakdown(
    val memberId: String,
    val itemsSubtotal: Double,
    val taxShare: Double,
    val tipShare: Double,
    val totalAmount: Double,
    val assignedItems: List<ExpenseItem>
)

data class ItemizedSplitResult(
    val expenseId: String,
    val totalAmount: Double,
    val itemsSubtotal: Double,
    val taxAmount: Double,
    val tipAmount: Double,
    val splits: List<ExpenseSplit>,
    val memberBreakdowns: Map<String, MemberBreakdown>
)

object ItemizedSplitAllocator {

    fun convertParsedItemsToExpenseItems(
        expenseId: String,
        parsedItems: List<ParsedReceiptItem>
    ): List<ExpenseItem> {
        return parsedItems.map { item ->
            ExpenseItem(
                id = item.id,
                expenseId = expenseId,
                name = if (item.quantity > 1) "${item.name} (${item.quantity}x)" else item.name,
                price = (item.price * item.quantity * 100.0).roundToLong() / 100.0,
                assignedMemberIds = item.assignedMemberIds
            )
        }
    }

    fun assignMemberToItem(
        items: List<ExpenseItem>,
        itemId: String,
        memberId: String
    ): List<ExpenseItem> {
        return items.map { item ->
            if (item.id == itemId) {
                if (memberId in item.assignedMemberIds) item
                else item.copy(assignedMemberIds = item.assignedMemberIds + memberId)
            } else item
        }
    }

    fun unassignMemberFromItem(
        items: List<ExpenseItem>,
        itemId: String,
        memberId: String
    ): List<ExpenseItem> {
        return items.map { item ->
            if (item.id == itemId) {
                item.copy(assignedMemberIds = item.assignedMemberIds - memberId)
            } else item
        }
    }

    fun toggleMemberAssignment(
        items: List<ExpenseItem>,
        itemId: String,
        memberId: String
    ): List<ExpenseItem> {
        return items.map { item ->
            if (item.id == itemId) {
                val updatedMembers = if (memberId in item.assignedMemberIds) {
                    item.assignedMemberIds - memberId
                } else {
                    item.assignedMemberIds + memberId
                }
                item.copy(assignedMemberIds = updatedMembers)
            } else item
        }
    }

    fun assignAllMembersToItem(
        items: List<ExpenseItem>,
        itemId: String,
        allMemberIds: List<String>
    ): List<ExpenseItem> {
        return items.map { item ->
            if (item.id == itemId) {
                item.copy(assignedMemberIds = allMemberIds.distinct())
            } else item
        }
    }

    fun clearMemberAssignmentsFromItem(
        items: List<ExpenseItem>,
        itemId: String
    ): List<ExpenseItem> {
        return items.map { item ->
            if (item.id == itemId) {
                item.copy(assignedMemberIds = emptyList())
            } else item
        }
    }

    fun addItem(
        items: List<ExpenseItem>,
        newItem: ExpenseItem
    ): List<ExpenseItem> {
        return items + newItem
    }

    fun removeItem(
        items: List<ExpenseItem>,
        itemId: String
    ): List<ExpenseItem> {
        return items.filterNot { it.id == itemId }
    }

    fun updateItem(
        items: List<ExpenseItem>,
        updatedItem: ExpenseItem
    ): List<ExpenseItem> {
        return items.map { if (it.id == updatedItem.id) updatedItem else it }
    }

    fun calculateItemizedSplits(
        expenseId: String,
        items: List<ExpenseItem>,
        allMemberIds: List<String>,
        taxAmount: Double = 0.0,
        tipAmount: Double = 0.0,
        splitMode: TaxTipSplitMode = TaxTipSplitMode.PROPORTIONAL
    ): ItemizedSplitResult {
        val memberSubtotals = allMemberIds.associateWith { 0.0 }.toMutableMap()
        val memberAssignedItems = allMemberIds.associateWith { mutableListOf<ExpenseItem>() }

        val itemsSubtotal = items.sumOf { it.price }

        for (item in items) {
            val assigned = item.assignedMemberIds.ifEmpty { allMemberIds }
            if (assigned.isEmpty()) continue

            val perPersonItemShare = item.price / assigned.size
            for (mId in assigned) {
                memberSubtotals[mId] = (memberSubtotals[mId] ?: 0.0) + perPersonItemShare
                memberAssignedItems[mId]?.add(item)
            }
        }

        val roundedSubtotal = roundTwoDecimals(itemsSubtotal)
        val roundedTax = roundTwoDecimals(taxAmount)
        val roundedTip = roundTwoDecimals(tipAmount)
        val expectedTotal = roundTwoDecimals(roundedSubtotal + roundedTax + roundedTip)

        val breakdowns = mutableMapOf<String, MemberBreakdown>()
        val splits = mutableListOf<ExpenseSplit>()

        val activeMembers = if (splitMode == TaxTipSplitMode.PROPORTIONAL) {
            allMemberIds.filter { (memberSubtotals[it] ?: 0.0) > 0.0 }
        } else {
            allMemberIds
        }

        val activeCount = activeMembers.size.coerceAtLeast(1)

        for (mId in allMemberIds) {
            val sub = roundTwoDecimals(memberSubtotals[mId] ?: 0.0)
            val taxShare: Double
            val tipShare: Double

            if (splitMode == TaxTipSplitMode.PROPORTIONAL) {
                if (roundedSubtotal > 0.0 && sub > 0.0) {
                    val ratio = sub / roundedSubtotal
                    taxShare = roundTwoDecimals(roundedTax * ratio)
                    tipShare = roundTwoDecimals(roundedTip * ratio)
                } else {
                    taxShare = 0.0
                    tipShare = 0.0
                }
            } else {
                taxShare = if (mId in activeMembers) roundTwoDecimals(roundedTax / activeCount) else 0.0
                tipShare = if (mId in activeMembers) roundTwoDecimals(roundedTip / activeCount) else 0.0
            }

            val memberTotal = roundTwoDecimals(sub + taxShare + tipShare)

            val breakdown = MemberBreakdown(
                memberId = mId,
                itemsSubtotal = sub,
                taxShare = taxShare,
                tipShare = tipShare,
                totalAmount = memberTotal,
                assignedItems = memberAssignedItems[mId] ?: emptyList()
            )
            breakdowns[mId] = breakdown

            splits.add(
                ExpenseSplit(
                    expenseId = expenseId,
                    memberId = mId,
                    amount = memberTotal
                )
            )
        }

        // Penny-rounding adjustment so sum of splits equals expectedTotal exactly
        val currentSplitsSum = roundTwoDecimals(splits.sumOf { it.amount })
        val diff = roundTwoDecimals(expectedTotal - currentSplitsSum)

        if (diff != 0.0 && splits.isNotEmpty()) {
            val maxMemberId = breakdowns.maxByOrNull { it.value.totalAmount }?.key ?: splits.first().memberId
            val idx = splits.indexOfFirst { it.memberId == maxMemberId }.takeIf { it >= 0 } ?: (splits.size - 1)
            val targetSplit = splits[idx]
            val adjustedAmount = roundTwoDecimals(targetSplit.amount + diff)

            splits[idx] = targetSplit.copy(amount = adjustedAmount)

            val existingBreakdown = breakdowns[targetSplit.memberId]
            if (existingBreakdown != null) {
                breakdowns[targetSplit.memberId] = existingBreakdown.copy(
                    totalAmount = adjustedAmount
                )
            }
        }

        return ItemizedSplitResult(
            expenseId = expenseId,
            totalAmount = expectedTotal,
            itemsSubtotal = roundedSubtotal,
            taxAmount = roundedTax,
            tipAmount = roundedTip,
            splits = splits,
            memberBreakdowns = breakdowns
        )
    }

    private fun roundTwoDecimals(value: Double): Double {
        return (value * 100.0).roundToLong() / 100.0
    }
}
