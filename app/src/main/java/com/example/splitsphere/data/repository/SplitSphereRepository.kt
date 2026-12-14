package com.example.splitsphere.data.repository

import com.example.splitsphere.data.local.entity.Expense
import com.example.splitsphere.data.local.entity.ExpenseItem
import com.example.splitsphere.data.local.entity.ExpenseSplit
import com.example.splitsphere.data.local.entity.Group
import com.example.splitsphere.data.local.entity.Member
import com.example.splitsphere.data.local.entity.Settlement
import com.example.splitsphere.data.local.relation.ExpenseWithDetails
import com.example.splitsphere.data.local.relation.GroupWithDetails
import com.example.splitsphere.data.local.relation.GroupWithMembers
import com.example.splitsphere.domain.model.SimplifiedDebt
import kotlinx.coroutines.flow.Flow

interface SplitSphereRepository {
    // Group operations
    fun getAllGroupsFlow(): Flow<List<Group>>
    suspend fun getAllGroups(): List<Group>
    suspend fun getGroupById(groupId: String): Group?
    fun getGroupByIdFlow(groupId: String): Flow<Group?>
    fun getGroupWithMembersFlow(groupId: String): Flow<GroupWithMembers?>
    fun getGroupWithDetailsFlow(groupId: String): Flow<GroupWithDetails?>
    suspend fun getGroupWithDetails(groupId: String): GroupWithDetails?
    suspend fun insertGroup(group: Group)
    suspend fun updateGroup(group: Group)
    suspend fun deleteGroup(group: Group)
    suspend fun deleteGroupById(groupId: String)

    // Member operations
    fun getMembersForGroupFlow(groupId: String): Flow<List<Member>>
    suspend fun getMembersForGroup(groupId: String): List<Member>
    suspend fun getMemberById(memberId: String): Member?
    suspend fun insertMember(member: Member)
    suspend fun insertMembers(members: List<Member>)
    suspend fun updateMember(member: Member)
    suspend fun deleteMember(member: Member)
    suspend fun deleteMemberById(memberId: String)

    // Expense operations
    fun getExpensesForGroupFlow(groupId: String): Flow<List<Expense>>
    fun getExpensesWithDetailsForGroupFlow(groupId: String): Flow<List<ExpenseWithDetails>>
    suspend fun getExpensesWithDetailsForGroup(groupId: String): List<ExpenseWithDetails>
    fun getAllExpensesWithDetailsFlow(): Flow<List<ExpenseWithDetails>>
    suspend fun getAllExpensesWithDetails(): List<ExpenseWithDetails>
    suspend fun getExpenseWithDetailsById(expenseId: String): ExpenseWithDetails?
    fun getExpenseWithDetailsByIdFlow(expenseId: String): Flow<ExpenseWithDetails?>
    suspend fun insertExpenseWithDetails(expense: Expense, splits: List<ExpenseSplit>, items: List<ExpenseItem> = emptyList())
    suspend fun updateExpenseWithDetails(expense: Expense, splits: List<ExpenseSplit>, items: List<ExpenseItem> = emptyList())
    suspend fun deleteExpense(expenseId: String)

    // Settlement operations
    fun getSettlementsForGroupFlow(groupId: String): Flow<List<Settlement>>
    suspend fun getSettlementsForGroup(groupId: String): List<Settlement>
    suspend fun getSettlementById(settlementId: String): Settlement?
    suspend fun insertSettlement(settlement: Settlement)
    suspend fun updateSettlement(settlement: Settlement)
    suspend fun deleteSettlement(settlementId: String)

    // Domain Debt Simplification & Balances
    suspend fun getNetBalancesForGroup(groupId: String): Map<String, Double>
    fun getNetBalancesForGroupFlow(groupId: String): Flow<Map<String, Double>>
    suspend fun getSimplifiedDebtsForGroup(groupId: String): List<SimplifiedDebt>
    fun getSimplifiedDebtsForGroupFlow(groupId: String): Flow<List<SimplifiedDebt>>

    // Demo Seeding
    suspend fun seedDemoData()
}
