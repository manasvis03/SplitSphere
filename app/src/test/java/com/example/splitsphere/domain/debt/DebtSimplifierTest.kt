package com.example.splitsphere.domain.debt

import com.example.splitsphere.data.local.entity.Expense
import com.example.splitsphere.data.local.entity.ExpenseSplit
import com.example.splitsphere.data.local.entity.Settlement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DebtSimplifierTest {

    @Test
    fun `test calculateNetBalances without settlements`() {
        val alice = "alice"
        val bob = "bob"
        val charlie = "charlie"

        val expense1 = Expense(
            id = "exp1",
            groupId = "group1",
            paidByMemberId = alice,
            title = "Dinner",
            totalAmount = 90.0
        )
        val splits1 = listOf(
            ExpenseSplit(id = "s1", expenseId = "exp1", memberId = alice, amount = 30.0),
            ExpenseSplit(id = "s2", expenseId = "exp1", memberId = bob, amount = 30.0),
            ExpenseSplit(id = "s3", expenseId = "exp1", memberId = charlie, amount = 30.0)
        )

        val expense2 = Expense(
            id = "exp2",
            groupId = "group1",
            paidByMemberId = bob,
            title = "Taxi",
            totalAmount = 60.0
        )
        val splits2 = listOf(
            ExpenseSplit(id = "s4", expenseId = "exp2", memberId = alice, amount = 20.0),
            ExpenseSplit(id = "s5", expenseId = "exp2", memberId = bob, amount = 20.0),
            ExpenseSplit(id = "s6", expenseId = "exp2", memberId = charlie, amount = 20.0)
        )

        val balances = DebtSimplifier.calculateNetBalances(
            memberIds = listOf(alice, bob, charlie),
            expensesWithSplits = listOf(
                expense1 to splits1,
                expense2 to splits2
            ),
            settlements = emptyList()
        )

        assertEquals(40.0, balances[alice]!!, 0.01)
        assertEquals(10.0, balances[bob]!!, 0.01)
        assertEquals(-50.0, balances[charlie]!!, 0.01)
    }

    @Test
    fun `test calculateNetBalances with settlements`() {
        val alice = "alice"
        val bob = "bob"

        val expense = Expense(
            id = "exp1",
            groupId = "group1",
            paidByMemberId = alice,
            title = "Hotel",
            totalAmount = 100.0
        )
        val splits = listOf(
            ExpenseSplit(id = "s1", expenseId = "exp1", memberId = alice, amount = 50.0),
            ExpenseSplit(id = "s2", expenseId = "exp1", memberId = bob, amount = 50.0)
        )

        val settlement = Settlement(
            id = "set1",
            groupId = "group1",
            payerId = bob,
            payeeId = alice,
            amount = 50.0
        )

        val balances = DebtSimplifier.calculateNetBalances(
            memberIds = listOf(alice, bob),
            expensesWithSplits = listOf(expense to splits),
            settlements = listOf(settlement)
        )

        assertEquals(0.0, balances[alice]!!, 0.01)
        assertEquals(0.0, balances[bob]!!, 0.01)
    }

    @Test
    fun `test simplifyDebts reduces transactions`() {
        val balances = mapOf(
            "alice" to 40.0,
            "bob" to 10.0,
            "charlie" to -50.0
        )

        val debts = DebtSimplifier.simplifyDebts(balances)

        assertEquals(2, debts.size)

        val charlieToAlice = debts.find { it.fromMemberId == "charlie" && it.toMemberId == "alice" }
        val charlieToBob = debts.find { it.fromMemberId == "charlie" && it.toMemberId == "bob" }

        assertTrue(charlieToAlice != null)
        assertEquals(40.0, charlieToAlice!!.amount, 0.01)

        assertTrue(charlieToBob != null)
        assertEquals(10.0, charlieToBob!!.amount, 0.01)
    }

    @Test
    fun `test simplifyDebts circular debts`() {
        val balances = mapOf(
            "a" to 0.0,
            "b" to 0.0,
            "c" to 0.0
        )

        val debts = DebtSimplifier.simplifyDebts(balances)
        assertTrue(debts.isEmpty())
    }

    @Test
    fun `test simplifyDebts complex scenario`() {
        val balances = mapOf(
            "A" to -100.0,
            "B" to -50.0,
            "C" to 120.0,
            "D" to 30.0
        )

        val debts = DebtSimplifier.simplifyDebts(balances)

        val totalPayment = debts.sumOf { it.amount }
        assertEquals(150.0, totalPayment, 0.01)

        assertTrue(debts.size <= 3)
    }
}
