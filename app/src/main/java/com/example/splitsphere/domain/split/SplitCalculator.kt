package com.example.splitsphere.domain.split

import com.example.splitsphere.data.local.entity.ExpenseItem
import com.example.splitsphere.data.local.entity.ExpenseSplit
import kotlin.math.roundToLong

object SplitCalculator {

    fun calculateEqualSplits(
        expenseId: String,
        totalAmount: Double,
        memberIds: List<String>
    ): List<ExpenseSplit> {
        if (memberIds.isEmpty()) return emptyList()

        val baseShare = (totalAmount / memberIds.size * 100.0).roundToLong() / 100.0
        val splits = memberIds.map { memberId ->
            ExpenseSplit(
                expenseId = expenseId,
                memberId = memberId,
                amount = baseShare
            )
        }.toMutableList()

        val currentSum = splits.sumOf { it.amount }
        val diff = ((totalAmount - currentSum) * 100.0).roundToLong() / 100.0
        if (diff != 0.0 && splits.isNotEmpty()) {
            val lastSplit = splits.last()
            val adjustedAmount = ((lastSplit.amount + diff) * 100.0).roundToLong() / 100.0
            splits[splits.size - 1] = lastSplit.copy(amount = adjustedAmount)
        }

        return splits
    }

    fun calculateExactSplits(
        expenseId: String,
        exactAmounts: Map<String, Double>
    ): List<ExpenseSplit> {
        return exactAmounts.map { (memberId, amount) ->
            ExpenseSplit(
                expenseId = expenseId,
                memberId = memberId,
                amount = (amount * 100.0).roundToLong() / 100.0
            )
        }
    }

    fun calculatePercentageSplits(
        expenseId: String,
        totalAmount: Double,
        percentages: Map<String, Double>
    ): List<ExpenseSplit> {
        return percentages.map { (memberId, pct) ->
            val amount = ((totalAmount * (pct / 100.0)) * 100.0).roundToLong() / 100.0
            ExpenseSplit(
                expenseId = expenseId,
                memberId = memberId,
                amount = amount,
                percentage = pct
            )
        }
    }

    fun calculateSharesSplits(
        expenseId: String,
        totalAmount: Double,
        sharesMap: Map<String, Double>
    ): List<ExpenseSplit> {
        val totalShares = sharesMap.values.sum()
        if (totalShares <= 0.0) return emptyList()

        return sharesMap.map { (memberId, shares) ->
            val amount = ((totalAmount * (shares / totalShares)) * 100.0).roundToLong() / 100.0
            ExpenseSplit(
                expenseId = expenseId,
                memberId = memberId,
                amount = amount,
                shares = shares
            )
        }
    }

    fun calculateItemizedSplits(
        expenseId: String,
        items: List<ExpenseItem>,
        allMemberIds: List<String>,
        taxAmount: Double = 0.0,
        tipAmount: Double = 0.0,
        splitMode: TaxTipSplitMode = TaxTipSplitMode.PROPORTIONAL
    ): List<ExpenseSplit> {
        return ItemizedSplitAllocator.calculateItemizedSplits(
            expenseId = expenseId,
            items = items,
            allMemberIds = allMemberIds,
            taxAmount = taxAmount,
            tipAmount = tipAmount,
            splitMode = splitMode
        ).splits
    }
}
