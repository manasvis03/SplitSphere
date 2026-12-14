package com.example.splitsphere.ui.analytics

import com.example.splitsphere.data.local.entity.Expense
import com.example.splitsphere.data.local.entity.Group
import com.example.splitsphere.data.local.entity.Member
import com.example.splitsphere.data.repository.FakeExpenseDao
import com.example.splitsphere.data.repository.FakeExpenseItemDao
import com.example.splitsphere.data.repository.FakeExpenseSplitDao
import com.example.splitsphere.data.repository.FakeGroupDao
import com.example.splitsphere.data.repository.FakeMemberDao
import com.example.splitsphere.data.repository.FakeSettlementDao
import com.example.splitsphere.data.repository.SplitSphereRepository
import com.example.splitsphere.data.repository.SplitSphereRepositoryImpl
import com.example.splitsphere.domain.split.SplitCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AnalyticsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var fakeGroupDao: FakeGroupDao
    private lateinit var fakeMemberDao: FakeMemberDao
    private lateinit var fakeExpenseDao: FakeExpenseDao
    private lateinit var fakeExpenseSplitDao: FakeExpenseSplitDao
    private lateinit var fakeExpenseItemDao: FakeExpenseItemDao
    private lateinit var fakeSettlementDao: FakeSettlementDao
    private lateinit var repository: SplitSphereRepository

    private lateinit var viewModel: AnalyticsViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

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

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testAnalyticsFilteringAndTimeRanges() = runTest {
        val group1 = Group(id = "g1", name = "Group 1", category = "Travel")
        val group2 = Group(id = "g2", name = "Group 2", category = "Food")
        repository.insertGroup(group1)
        repository.insertGroup(group2)

        val member1 = Member(id = "m1", groupId = "g1", name = "Alice")
        val member2 = Member(id = "m2", groupId = "g2", name = "Bob")
        repository.insertMember(member1)
        repository.insertMember(member2)

        val currentTime = System.currentTimeMillis()

        // Expense 1: Today in g1
        val expenseTodayG1 = Expense(
            id = "e1",
            groupId = "g1",
            paidByMemberId = "m1",
            title = "Lunch Today G1",
            totalAmount = 100.0,
            category = "Food",
            date = currentTime
        )
        repository.insertExpenseWithDetails(expenseTodayG1, SplitCalculator.calculateEqualSplits("e1", 100.0, listOf("m1")))

        // Expense 2: Today in g2
        val expenseTodayG2 = Expense(
            id = "e2",
            groupId = "g2",
            paidByMemberId = "m2",
            title = "Dinner Today G2",
            totalAmount = 200.0,
            category = "Food",
            date = currentTime
        )
        repository.insertExpenseWithDetails(expenseTodayG2, SplitCalculator.calculateEqualSplits("e2", 200.0, listOf("m2")))

        // Expense 3: 45 days ago in g1
        val pastTime = currentTime - (45L * 24 * 60 * 60 * 1000)
        val expenseOldG1 = Expense(
            id = "e3",
            groupId = "g1",
            paidByMemberId = "m1",
            title = "Old Hotel G1",
            totalAmount = 500.0,
            category = "Travel",
            date = pastTime
        )
        repository.insertExpenseWithDetails(expenseOldG1, SplitCalculator.calculateEqualSplits("e3", 500.0, listOf("m1")))

        viewModel = AnalyticsViewModel(repository)
        testScheduler.advanceUntilIdle()

        val stateAll = viewModel.uiState.value
        assertNull("Error should be null: ${stateAll.error}", stateAll.error)
        assertEquals(800.0, stateAll.totalSpending, 0.01)
        assertEquals(800.0, stateAll.totalSpent, 0.01)
        assertEquals(3, stateAll.filteredExpenses.size)
        assertEquals(2, stateAll.donutSlices.size)
        assertEquals(3, stateAll.trendlinePoints.size)

        // Test Group Filter (g1 only)
        viewModel.setGroupFilter("g1")
        testScheduler.advanceUntilIdle()
        val stateG1 = viewModel.uiState.value
        assertEquals(600.0, stateG1.totalSpending, 0.01)
        assertEquals(2, stateG1.filteredExpenses.size)

        // Test Time Filter (TODAY) with Group Filter (g1 only) -> should be 100.0
        viewModel.setTimeRange(TimeRange.TODAY)
        testScheduler.advanceUntilIdle()
        val stateTodayG1 = viewModel.uiState.value
        assertEquals(100.0, stateTodayG1.totalSpending, 0.01)
        assertEquals(1, stateTodayG1.filteredExpenses.size)
        assertEquals(100.0, stateTodayG1.categoryBreakdown["Food"]!!, 0.01)
        assertEquals(100.0, stateTodayG1.donutSlices["Food"]!!, 0.01)

        // Reset Group Filter to All Groups ("All Time" + All Groups should be 800.0)
        viewModel.setGroupFilter(null)
        viewModel.setTimeRange(TimeRange.ALL_TIME)
        testScheduler.advanceUntilIdle()
        val stateAllAgain = viewModel.uiState.value
        assertEquals(800.0, stateAllAgain.totalSpending, 0.01)
        assertEquals(3, stateAllAgain.filteredExpenses.size)
    }
}
