package com.example.splitsphere.data.repository

import com.example.splitsphere.data.local.dao.ExpenseDao
import com.example.splitsphere.data.local.dao.ExpenseItemDao
import com.example.splitsphere.data.local.dao.ExpenseSplitDao
import com.example.splitsphere.data.local.dao.GroupDao
import com.example.splitsphere.data.local.dao.MemberDao
import com.example.splitsphere.data.local.dao.SettlementDao
import com.example.splitsphere.data.local.entity.Expense
import com.example.splitsphere.data.local.entity.ExpenseItem
import com.example.splitsphere.data.local.entity.ExpenseSplit
import com.example.splitsphere.data.local.entity.Group
import com.example.splitsphere.data.local.entity.Member
import com.example.splitsphere.data.local.entity.Settlement
import com.example.splitsphere.data.local.relation.ExpenseWithDetails
import com.example.splitsphere.data.local.relation.GroupWithDetails
import com.example.splitsphere.data.local.relation.GroupWithMembers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class FakeGroupDao : GroupDao {
    val groups = mutableListOf<Group>()

    override suspend fun insertGroup(group: Group) {
        groups.removeAll { it.id == group.id }
        groups.add(group)
    }

    override suspend fun updateGroup(group: Group) {
        insertGroup(group)
    }

    override suspend fun deleteGroup(group: Group) {
        groups.removeAll { it.id == group.id }
    }

    override suspend fun deleteGroupById(groupId: String) {
        groups.removeAll { it.id == groupId }
    }

    override suspend fun deleteAllGroups() {
        groups.clear()
    }

    override suspend fun getGroupById(groupId: String): Group? {
        return groups.find { it.id == groupId }
    }

    override fun getGroupByIdFlow(groupId: String): Flow<Group?> {
        return flowOf(groups.find { it.id == groupId })
    }

    override fun getAllGroupsFlow(): Flow<List<Group>> {
        return flowOf(groups.filter { !it.isArchived })
    }

    override suspend fun getAllGroups(): List<Group> {
        return groups.filter { !it.isArchived }
    }

    override fun getGroupWithMembersFlow(groupId: String): Flow<GroupWithMembers?> {
        return flowOf(null)
    }

    override fun getGroupWithDetailsFlow(groupId: String): Flow<GroupWithDetails?> {
        return flowOf(null)
    }

    override suspend fun getGroupWithDetails(groupId: String): GroupWithDetails? {
        return null
    }
}

class FakeMemberDao : MemberDao {
    val members = mutableListOf<Member>()

    override suspend fun insertMember(member: Member) {
        members.removeAll { it.id == member.id }
        members.add(member)
    }

    override suspend fun insertMembers(members: List<Member>) {
        members.forEach { insertMember(it) }
    }

    override suspend fun updateMember(member: Member) {
        insertMember(member)
    }

    override suspend fun deleteMember(member: Member) {
        members.removeAll { it.id == member.id }
    }

    override suspend fun deleteMemberById(memberId: String) {
        members.removeAll { it.id == memberId }
    }

    override suspend fun getMemberById(memberId: String): Member? {
        return members.find { it.id == memberId }
    }

    override fun getMembersForGroupFlow(groupId: String): Flow<List<Member>> {
        return flowOf(members.filter { it.groupId == groupId })
    }

    override suspend fun getMembersForGroup(groupId: String): List<Member> {
        return members.filter { it.groupId == groupId }
    }
}

class FakeExpenseDao(
    private val memberDao: FakeMemberDao,
    private val splitDao: FakeExpenseSplitDao,
    private val itemDao: FakeExpenseItemDao
) : ExpenseDao {
    val expenses = mutableListOf<Expense>()

    override suspend fun insertExpense(expense: Expense) {
        expenses.removeAll { it.id == expense.id }
        expenses.add(expense)
    }

    override suspend fun updateExpense(expense: Expense) {
        insertExpense(expense)
    }

    override suspend fun deleteExpense(expense: Expense) {
        expenses.removeAll { it.id == expense.id }
    }

    override suspend fun deleteExpenseById(expenseId: String) {
        expenses.removeAll { it.id == expenseId }
    }

    override suspend fun getExpenseById(expenseId: String): Expense? {
        return expenses.find { it.id == expenseId }
    }

    override suspend fun getExpenseWithDetails(expenseId: String): ExpenseWithDetails? {
        val expense = getExpenseById(expenseId) ?: return null
        val paidBy = memberDao.members.find { it.id == expense.paidByMemberId }
        val splits = splitDao.splits.filter { it.expenseId == expenseId }
        val items = itemDao.items.filter { it.expenseId == expenseId }
        return ExpenseWithDetails(expense, paidBy, splits, items)
    }

    override fun getExpenseWithDetailsFlow(expenseId: String): Flow<ExpenseWithDetails?> {
        val expense = expenses.find { it.id == expenseId } ?: return flowOf(null)
        val paidBy = memberDao.members.find { it.id == expense.paidByMemberId }
        val splits = splitDao.splits.filter { it.expenseId == expenseId }
        val items = itemDao.items.filter { it.expenseId == expenseId }
        return flowOf(ExpenseWithDetails(expense, paidBy, splits, items))
    }

    override fun getExpensesWithDetailsForGroupFlow(groupId: String): Flow<List<ExpenseWithDetails>> {
        val list = expenses.filter { it.groupId == groupId }.map { exp ->
            val paidBy = memberDao.members.find { it.id == exp.paidByMemberId }
            val splits = splitDao.splits.filter { it.expenseId == exp.id }
            val items = itemDao.items.filter { it.expenseId == exp.id }
            ExpenseWithDetails(exp, paidBy, splits, items)
        }
        return flowOf(list)
    }

    override suspend fun getExpensesWithDetailsForGroup(groupId: String): List<ExpenseWithDetails> {
        return expenses.filter { it.groupId == groupId }.map { exp ->
            val paidBy = memberDao.members.find { it.id == exp.paidByMemberId }
            val splits = splitDao.splits.filter { it.expenseId == exp.id }
            val items = itemDao.items.filter { it.expenseId == exp.id }
            ExpenseWithDetails(exp, paidBy, splits, items)
        }
    }

    override fun getExpensesForGroupFlow(groupId: String): Flow<List<Expense>> {
        return flowOf(expenses.filter { it.groupId == groupId })
    }

    override suspend fun getExpensesForGroup(groupId: String): List<Expense> {
        return expenses.filter { it.groupId == groupId }
    }

    override fun getAllExpensesWithDetailsFlow(): Flow<List<ExpenseWithDetails>> {
        val list = expenses.map { exp ->
            val paidBy = memberDao.members.find { it.id == exp.paidByMemberId }
            val splits = splitDao.splits.filter { it.expenseId == exp.id }
            val items = itemDao.items.filter { it.expenseId == exp.id }
            ExpenseWithDetails(exp, paidBy, splits, items)
        }
        return flowOf(list)
    }

    override suspend fun getAllExpensesWithDetails(): List<ExpenseWithDetails> {
        return expenses.map { exp ->
            val paidBy = memberDao.members.find { it.id == exp.paidByMemberId }
            val splits = splitDao.splits.filter { it.expenseId == exp.id }
            val items = itemDao.items.filter { it.expenseId == exp.id }
            ExpenseWithDetails(exp, paidBy, splits, items)
        }
    }
}

class FakeExpenseSplitDao : ExpenseSplitDao {
    val splits = mutableListOf<ExpenseSplit>()

    override suspend fun insertSplits(splits: List<ExpenseSplit>) {
        splits.forEach { insertSplit(it) }
    }

    override suspend fun insertSplit(split: ExpenseSplit) {
        this.splits.removeAll { it.id == split.id }
        this.splits.add(split)
    }

    override suspend fun deleteSplitsForExpense(expenseId: String) {
        splits.removeAll { it.expenseId == expenseId }
    }

    override suspend fun getSplitsForExpense(expenseId: String): List<ExpenseSplit> {
        return splits.filter { it.expenseId == expenseId }
    }

    override fun getSplitsForExpenseFlow(expenseId: String): Flow<List<ExpenseSplit>> {
        return flowOf(splits.filter { it.expenseId == expenseId })
    }

    override suspend fun getSplitsForGroup(groupId: String): List<ExpenseSplit> {
        return splits
    }
}

class FakeExpenseItemDao : ExpenseItemDao {
    val items = mutableListOf<ExpenseItem>()

    override suspend fun insertItems(items: List<ExpenseItem>) {
        items.forEach { insertItem(it) }
    }

    override suspend fun insertItem(item: ExpenseItem) {
        items.removeAll { it.id == item.id }
        items.add(item)
    }

    override suspend fun deleteItemsForExpense(expenseId: String) {
        items.removeAll { it.expenseId == expenseId }
    }

    override suspend fun getItemsForExpense(expenseId: String): List<ExpenseItem> {
        return items.filter { it.expenseId == expenseId }
    }

    override fun getItemsForExpenseFlow(expenseId: String): Flow<List<ExpenseItem>> {
        return flowOf(items.filter { it.expenseId == expenseId })
    }
}

class FakeSettlementDao : SettlementDao {
    val settlements = mutableListOf<Settlement>()

    override suspend fun insertSettlement(settlement: Settlement) {
        settlements.removeAll { it.id == settlement.id }
        settlements.add(settlement)
    }

    override suspend fun updateSettlement(settlement: Settlement) {
        insertSettlement(settlement)
    }

    override suspend fun deleteSettlement(settlement: Settlement) {
        settlements.removeAll { it.id == settlement.id }
    }

    override suspend fun deleteSettlementById(settlementId: String) {
        settlements.removeAll { it.id == settlementId }
    }

    override suspend fun getSettlementById(settlementId: String): Settlement? {
        return settlements.find { it.id == settlementId }
    }

    override fun getSettlementsForGroupFlow(groupId: String): Flow<List<Settlement>> {
        return flowOf(settlements.filter { it.groupId == groupId })
    }

    override suspend fun getSettlementsForGroup(groupId: String): List<Settlement> {
        return settlements.filter { it.groupId == groupId }
    }
}
