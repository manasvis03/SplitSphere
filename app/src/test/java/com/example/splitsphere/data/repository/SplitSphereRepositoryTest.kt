package com.example.splitsphere.data.repository

import com.example.splitsphere.data.local.entity.Expense
import com.example.splitsphere.data.local.entity.Group
import com.example.splitsphere.data.local.entity.Member
import com.example.splitsphere.data.local.entity.Settlement
import com.example.splitsphere.domain.split.SplitCalculator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

class SplitSphereRepositoryTest {

    private lateinit var fakeGroupDao: FakeGroupDao
    private lateinit var fakeMemberDao: FakeMemberDao
    private lateinit var fakeExpenseDao: FakeExpenseDao
    private lateinit var fakeExpenseSplitDao: FakeExpenseSplitDao
    private lateinit var fakeExpenseItemDao: FakeExpenseItemDao
    private lateinit var fakeSettlementDao: FakeSettlementDao

    private lateinit var repository: SplitSphereRepository

    @Before
    fun setup() {
        fakeGroupDao = FakeGroupDao()
        fakeMemberDao = FakeMemberDao()
        fakeExpenseSplitDao = FakeExpenseSplitDao()
        fakeExpenseItemDao = FakeExpenseItemDao()
        fakeExpenseDao = FakeExpenseDao(fakeMemberDao, fakeExpenseSplitDao, fakeExpenseItemDao)
        fakeSettlementDao = FakeSettlementDao()

        repository = SplitSphereRepositoryImpl(
            groupDao = fakeGroupDao,
            memberDao = fakeMemberDao,
            expenseDao = fakeExpenseDao,
            expenseSplitDao = fakeExpenseSplitDao,
            expenseItemDao = fakeExpenseItemDao,
            settlementDao = fakeSettlementDao
        )
    }

    @Test
    fun testGroupCRUD() = runBlocking {
        val group = Group(id = "g1", name = "Trip to Hawaii", category = "Travel")
        repository.insertGroup(group)

        val retrievedGroup = repository.getGroupById("g1")
        assertNotNull(retrievedGroup)
        assertEquals("Trip to Hawaii", retrievedGroup?.name)

        val allGroups = repository.getAllGroups()
        assertEquals(1, allGroups.size)

        repository.deleteGroupById("g1")
        val emptyGroups = repository.getAllGroups()
        assertEquals(0, emptyGroups.size)
    }

    @Test
    fun testExpenseAndDebtSimplificationIntegration() = runBlocking {
        val group = Group(id = "g1", name = "Dinner Party")
        repository.insertGroup(group)

        val m1 = Member(id = "m1", groupId = "g1", name = "Alice")
        val m2 = Member(id = "m2", groupId = "g1", name = "Bob")
        val m3 = Member(id = "m3", groupId = "g1", name = "Charlie")
        repository.insertMembers(listOf(m1, m2, m3))

        val expense = Expense(
            id = "e1",
            groupId = "g1",
            paidByMemberId = "m1",
            title = "Dinner",
            totalAmount = 90.0
        )
        val splits = SplitCalculator.calculateEqualSplits("e1", 90.0, listOf("m1", "m2", "m3"))
        repository.insertExpenseWithDetails(expense, splits)

        val balances = repository.getNetBalancesForGroup("g1")
        assertEquals(60.0, balances["m1"]!!, 0.01)
        assertEquals(-30.0, balances["m2"]!!, 0.01)
        assertEquals(-30.0, balances["m3"]!!, 0.01)

        val simplifiedDebts = repository.getSimplifiedDebtsForGroup("g1")
        assertEquals(2, simplifiedDebts.size)

        val settlement = Settlement(id = "s1", groupId = "g1", payerId = "m2", payeeId = "m1", amount = 30.0)
        repository.insertSettlement(settlement)

        val newBalances = repository.getNetBalancesForGroup("g1")
        assertEquals(30.0, newBalances["m1"]!!, 0.01)
        assertEquals(0.0, newBalances["m2"]!!, 0.01)
        assertEquals(-30.0, newBalances["m3"]!!, 0.01)
    }

    @Test
    fun testFlows() = runBlocking {
        val group = Group(id = "g1", name = "Road Trip")
        repository.insertGroup(group)

        val groupsFlow = repository.getAllGroupsFlow().first()
        assertEquals(1, groupsFlow.size)
        assertEquals("Road Trip", groupsFlow[0].name)
    }
}
