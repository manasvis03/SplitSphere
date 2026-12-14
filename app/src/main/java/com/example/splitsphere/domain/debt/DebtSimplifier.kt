package com.example.splitsphere.domain.debt

import com.example.splitsphere.data.local.entity.Expense
import com.example.splitsphere.data.local.entity.ExpenseSplit
import com.example.splitsphere.data.local.entity.Settlement
import com.example.splitsphere.data.local.relation.ExpenseWithDetails
import com.example.splitsphere.domain.model.SimplifiedDebt
import java.util.PriorityQueue
import kotlin.math.roundToLong

object DebtSimplifier {

    private const val EPSILON = 0.001

    fun calculateNetBalancesFromDetails(
        memberIds: List<String>,
        expensesWithDetails: List<ExpenseWithDetails>,
        settlements: List<Settlement>
    ): Map<String, Double> {
        val expenseSplitsPair = expensesWithDetails.map { it.expense to it.splits }
        return calculateNetBalances(memberIds, expenseSplitsPair, settlements)
    }

    fun calculateNetBalances(
        memberIds: List<String>,
        expensesWithSplits: List<Pair<Expense, List<ExpenseSplit>>>,
        settlements: List<Settlement>
    ): Map<String, Double> {
        val balances = memberIds.associateWith { 0.0 }.toMutableMap()

        for ((expense, splits) in expensesWithSplits) {
            val currentPayerBal = balances.getOrDefault(expense.paidByMemberId, 0.0)
            balances[expense.paidByMemberId] = currentPayerBal + expense.totalAmount

            for (split in splits) {
                val currentMemberBal = balances.getOrDefault(split.memberId, 0.0)
                balances[split.memberId] = currentMemberBal - split.amount
            }
        }

        for (settlement in settlements) {
            val currentPayerBal = balances.getOrDefault(settlement.payerId, 0.0)
            balances[settlement.payerId] = currentPayerBal + settlement.amount

            val currentPayeeBal = balances.getOrDefault(settlement.payeeId, 0.0)
            balances[settlement.payeeId] = currentPayeeBal - settlement.amount
        }

        return balances.mapValues { (_, value) ->
            (value * 100.0).roundToLong() / 100.0
        }
    }

    private data class Debtor(val memberId: String, var amountOwed: Double)
    private data class Creditor(val memberId: String, var amountToReceive: Double)

    fun simplifyDebts(balances: Map<String, Double>): List<SimplifiedDebt> {
        val debtors = PriorityQueue<Debtor> { d1, d2 -> d2.amountOwed.compareTo(d1.amountOwed) }
        val creditors = PriorityQueue<Creditor> { c1, c2 -> c2.amountToReceive.compareTo(c1.amountToReceive) }

        for ((memberId, netBal) in balances) {
            if (netBal < -EPSILON) {
                debtors.add(Debtor(memberId, -netBal))
            } else if (netBal > EPSILON) {
                creditors.add(Creditor(memberId, netBal))
            }
        }

        val result = mutableListOf<SimplifiedDebt>()

        while (debtors.isNotEmpty() && creditors.isNotEmpty()) {
            val debtor = debtors.poll()!!
            val creditor = creditors.poll()!!

            val paymentAmount = minOf(debtor.amountOwed, creditor.amountToReceive)
            val roundedAmount = (paymentAmount * 100.0).roundToLong() / 100.0

            if (roundedAmount > 0.0) {
                result.add(
                    SimplifiedDebt(
                        fromMemberId = debtor.memberId,
                        toMemberId = creditor.memberId,
                        amount = roundedAmount
                    )
                )
            }

            debtor.amountOwed -= paymentAmount
            creditor.amountToReceive -= paymentAmount

            if (debtor.amountOwed > EPSILON) {
                debtors.add(debtor)
            }
            if (creditor.amountToReceive > EPSILON) {
                creditors.add(creditor)
            }
        }

        return result
    }
}
