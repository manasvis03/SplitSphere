package com.example.splitsphere.data.repository

import androidx.room.withTransaction
import com.example.splitsphere.data.local.SplitSphereDatabase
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
import com.example.splitsphere.domain.debt.DebtSimplifier
import com.example.splitsphere.domain.model.SimplifiedDebt
import com.example.splitsphere.domain.split.SplitCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class SplitSphereRepositoryImpl(
    private val database: SplitSphereDatabase? = null,
    private val groupDao: GroupDao,
    private val memberDao: MemberDao,
    private val expenseDao: ExpenseDao,
    private val expenseSplitDao: ExpenseSplitDao,
    private val expenseItemDao: ExpenseItemDao,
    private val settlementDao: SettlementDao
) : SplitSphereRepository {

    constructor(database: SplitSphereDatabase) : this(
        database = database,
        groupDao = database.groupDao(),
        memberDao = database.memberDao(),
        expenseDao = database.expenseDao(),
        expenseSplitDao = database.expenseSplitDao(),
        expenseItemDao = database.expenseItemDao(),
        settlementDao = database.settlementDao()
    )

    constructor(
        groupDao: GroupDao,
        memberDao: MemberDao,
        expenseDao: ExpenseDao,
        expenseSplitDao: ExpenseSplitDao,
        expenseItemDao: ExpenseItemDao,
        settlementDao: SettlementDao
    ) : this(
        database = null,
        groupDao = groupDao,
        memberDao = memberDao,
        expenseDao = expenseDao,
        expenseSplitDao = expenseSplitDao,
        expenseItemDao = expenseItemDao,
        settlementDao = settlementDao
    )

    override fun getAllGroupsFlow(): Flow<List<Group>> = groupDao.getAllGroupsFlow()

    override suspend fun getAllGroups(): List<Group> = groupDao.getAllGroups()

    override suspend fun getGroupById(groupId: String): Group? = groupDao.getGroupById(groupId)

    override fun getGroupByIdFlow(groupId: String): Flow<Group?> = groupDao.getGroupByIdFlow(groupId)

    override fun getGroupWithMembersFlow(groupId: String): Flow<GroupWithMembers?> =
        groupDao.getGroupWithMembersFlow(groupId)

    override fun getGroupWithDetailsFlow(groupId: String): Flow<GroupWithDetails?> =
        groupDao.getGroupWithDetailsFlow(groupId)

    override suspend fun getGroupWithDetails(groupId: String): GroupWithDetails? =
        groupDao.getGroupWithDetails(groupId)

    override suspend fun insertGroup(group: Group) = groupDao.insertGroup(group)

    override suspend fun updateGroup(group: Group) = groupDao.updateGroup(group)

    override suspend fun deleteGroup(group: Group) = groupDao.deleteGroup(group)

    override suspend fun deleteGroupById(groupId: String) = groupDao.deleteGroupById(groupId)

    override fun getMembersForGroupFlow(groupId: String): Flow<List<Member>> =
        memberDao.getMembersForGroupFlow(groupId)

    override suspend fun getMembersForGroup(groupId: String): List<Member> =
        memberDao.getMembersForGroup(groupId)

    override suspend fun getMemberById(memberId: String): Member? = memberDao.getMemberById(memberId)

    override suspend fun insertMember(member: Member) = memberDao.insertMember(member)

    override suspend fun insertMembers(members: List<Member>) = memberDao.insertMembers(members)

    override suspend fun updateMember(member: Member) = memberDao.updateMember(member)

    override suspend fun deleteMember(member: Member) = memberDao.deleteMember(member)

    override suspend fun deleteMemberById(memberId: String) = memberDao.deleteMemberById(memberId)

    override fun getExpensesForGroupFlow(groupId: String): Flow<List<Expense>> =
        expenseDao.getExpensesForGroupFlow(groupId)

    override fun getExpensesWithDetailsForGroupFlow(groupId: String): Flow<List<ExpenseWithDetails>> =
        expenseDao.getExpensesWithDetailsForGroupFlow(groupId)

    override suspend fun getExpensesWithDetailsForGroup(groupId: String): List<ExpenseWithDetails> =
        expenseDao.getExpensesWithDetailsForGroup(groupId)

    override fun getAllExpensesWithDetailsFlow(): Flow<List<ExpenseWithDetails>> =
        expenseDao.getAllExpensesWithDetailsFlow()

    override suspend fun getAllExpensesWithDetails(): List<ExpenseWithDetails> =
        expenseDao.getAllExpensesWithDetails()

    override suspend fun getExpenseWithDetailsById(expenseId: String): ExpenseWithDetails? =
        expenseDao.getExpenseWithDetails(expenseId)

    override fun getExpenseWithDetailsByIdFlow(expenseId: String): Flow<ExpenseWithDetails?> =
        expenseDao.getExpenseWithDetailsFlow(expenseId)

    override suspend fun insertExpenseWithDetails(
        expense: Expense,
        splits: List<ExpenseSplit>,
        items: List<ExpenseItem>
    ) {
        expenseDao.insertExpense(expense)
        if (splits.isNotEmpty()) {
            expenseSplitDao.insertSplits(splits)
        }
        if (items.isNotEmpty()) {
            expenseItemDao.insertItems(items)
        }
    }

    override suspend fun updateExpenseWithDetails(
        expense: Expense,
        splits: List<ExpenseSplit>,
        items: List<ExpenseItem>
    ) {
        expenseDao.updateExpense(expense)
        expenseSplitDao.deleteSplitsForExpense(expense.id)
        if (splits.isNotEmpty()) {
            expenseSplitDao.insertSplits(splits)
        }
        expenseItemDao.deleteItemsForExpense(expense.id)
        if (items.isNotEmpty()) {
            expenseItemDao.insertItems(items)
        }
    }

    override suspend fun deleteExpense(expenseId: String) {
        expenseDao.deleteExpenseById(expenseId)
    }

    override fun getSettlementsForGroupFlow(groupId: String): Flow<List<Settlement>> =
        settlementDao.getSettlementsForGroupFlow(groupId)

    override suspend fun getSettlementsForGroup(groupId: String): List<Settlement> =
        settlementDao.getSettlementsForGroup(groupId)

    override suspend fun getSettlementById(settlementId: String): Settlement? =
        settlementDao.getSettlementById(settlementId)

    override suspend fun insertSettlement(settlement: Settlement) =
        settlementDao.insertSettlement(settlement)

    override suspend fun updateSettlement(settlement: Settlement) =
        settlementDao.updateSettlement(settlement)

    override suspend fun deleteSettlement(settlementId: String) =
        settlementDao.deleteSettlementById(settlementId)

    override suspend fun getNetBalancesForGroup(groupId: String): Map<String, Double> {
        val members = memberDao.getMembersForGroup(groupId)
        val expensesWithDetails = expenseDao.getExpensesWithDetailsForGroup(groupId)
        val settlements = settlementDao.getSettlementsForGroup(groupId)
        return DebtSimplifier.calculateNetBalancesFromDetails(
            memberIds = members.map { it.id },
            expensesWithDetails = expensesWithDetails,
            settlements = settlements
        )
    }

    override fun getNetBalancesForGroupFlow(groupId: String): Flow<Map<String, Double>> {
        return combine(
            memberDao.getMembersForGroupFlow(groupId),
            expenseDao.getExpensesWithDetailsForGroupFlow(groupId),
            settlementDao.getSettlementsForGroupFlow(groupId)
        ) { members, expensesWithDetails, settlements ->
            DebtSimplifier.calculateNetBalancesFromDetails(
                memberIds = members.map { it.id },
                expensesWithDetails = expensesWithDetails,
                settlements = settlements
            )
        }
    }

    override suspend fun getSimplifiedDebtsForGroup(groupId: String): List<SimplifiedDebt> {
        val balances = getNetBalancesForGroup(groupId)
        return DebtSimplifier.simplifyDebts(balances)
    }

    override fun getSimplifiedDebtsForGroupFlow(groupId: String): Flow<List<SimplifiedDebt>> {
        return combine(
            memberDao.getMembersForGroupFlow(groupId),
            expenseDao.getExpensesWithDetailsForGroupFlow(groupId),
            settlementDao.getSettlementsForGroupFlow(groupId)
        ) { members, expensesWithDetails, settlements ->
            val balances = DebtSimplifier.calculateNetBalancesFromDetails(
                memberIds = members.map { it.id },
                expensesWithDetails = expensesWithDetails,
                settlements = settlements
            )
            DebtSimplifier.simplifyDebts(balances)
        }
    }

    override suspend fun seedDemoData() {
        if (database != null) {
            database.withTransaction {
                seedDataAction()
            }
        } else {
            seedDataAction()
        }
    }

    private suspend fun seedDataAction() {
        groupDao.deleteAllGroups()

        val now = System.currentTimeMillis()
        val day = 24L * 3600 * 1000L

        val goaGroup = Group(id = "group_goa", name = "Weekend Trip to Goa", description = "Beaches, seafood & hotel stays", currency = "₹", createdAt = now - 120 * day)
        val flatGroup = Group(id = "group_flat", name = "Flatmates Rent & Utilities", description = "Monthly rent, utilities & pantry", currency = "₹", createdAt = now - 120 * day)
        val lifestyleGroup = Group(id = "group_lifestyle", name = "Shopping & Entertainment", description = "Concerts, shopping & dining out", currency = "₹", createdAt = now - 120 * day)

        insertGroup(goaGroup)
        insertGroup(flatGroup)
        insertGroup(lifestyleGroup)

        val goaMembers = listOf(
            Member(id = "member_alex", groupId = "group_goa", name = "Alex Smith", email = "alex.smith@oksbi", phoneNumber = "9876543210", isCurrentUser = true),
            Member(id = "member_sarah", groupId = "group_goa", name = "Sarah Jenkins", email = "sarah.j@paytm", phoneNumber = "9876543211", isCurrentUser = false),
            Member(id = "member_rahul", groupId = "group_goa", name = "Rahul Sharma", email = "rahul@ybl", phoneNumber = "9876543212", isCurrentUser = false)
        )
        val flatMembers = listOf(
            Member(id = "member_alex_flat", groupId = "group_flat", name = "Alex Smith", email = "alex.smith@oksbi", phoneNumber = "9876543210", isCurrentUser = true),
            Member(id = "member_david", groupId = "group_flat", name = "David Miller", email = "david@okicici", phoneNumber = "9876543214", isCurrentUser = false),
            Member(id = "member_emma", groupId = "group_flat", name = "Emma Watson", email = "emma@paytm", phoneNumber = "9876543215", isCurrentUser = false)
        )
        val lifestyleMembers = listOf(
            Member(id = "member_alex_life", groupId = "group_lifestyle", name = "Alex Smith", email = "alex.smith@oksbi", phoneNumber = "9876543210", isCurrentUser = true),
            Member(id = "member_michael", groupId = "group_lifestyle", name = "Michael Scott", email = "michael@ybl", phoneNumber = "9876543216", isCurrentUser = false),
            Member(id = "member_priya", groupId = "group_lifestyle", name = "Priya Patel", email = "priya@okaxis", phoneNumber = "9876543217", isCurrentUser = false)
        )

        insertMembers(goaMembers)
        insertMembers(flatMembers)
        insertMembers(lifestyleMembers)

        // ==================== DEMO DATA SETUP FOR TARGET NET: +₹3,450 (Owed: ₹4,200, Owe: ₹750) ====================
        // 1. Goa Group: Alex net = +₹3,000 (Owed ₹3,000)
        val expGoaId = "exp_goa_1"
        val expGoa = Expense(
            id = expGoaId,
            groupId = "group_goa",
            paidByMemberId = "member_alex",
            title = "Villa Stay & Beach Resort",
            totalAmount = 9000.0,
            category = "Travel",
            date = now - 2 * day,
            notes = "Resort booking",
            splitType = "EQUAL"
        )
        val splitsGoa = SplitCalculator.calculateEqualSplits(expGoaId, 9000.0, goaMembers.map { it.id })
        insertExpenseWithDetails(expGoa, splitsGoa, emptyList())

        val settlementGoa = Settlement(
            id = "settlement_goa_1",
            groupId = "group_goa",
            payerId = "member_sarah",
            payeeId = "member_alex",
            amount = 3000.0,
            date = now - 1 * day,
            notes = "Settled villa share"
        )
        insertSettlement(settlementGoa)

        // 2. Flat Group: Alex net = +₹1,200 (Owed ₹1,200)
        val expFlatId = "exp_flat_1"
        val expFlat = Expense(
            id = expFlatId,
            groupId = "group_flat",
            paidByMemberId = "member_alex_flat",
            title = "Monthly Apartment Rent",
            totalAmount = 15000.0,
            category = "Utilities",
            date = now - 5 * day,
            notes = "Apartment rent share",
            splitType = "EQUAL"
        )
        val splitsFlat = SplitCalculator.calculateEqualSplits(expFlatId, 15000.0, flatMembers.map { it.id })
        insertExpenseWithDetails(expFlat, splitsFlat, emptyList())

        val settlementFlat1 = Settlement(
            id = "settlement_flat_1",
            groupId = "group_flat",
            payerId = "member_david",
            payeeId = "member_alex_flat",
            amount = 5000.0,
            date = now - 3 * day,
            notes = "Rent transfer"
        )
        val settlementFlat2 = Settlement(
            id = "settlement_flat_2",
            groupId = "group_flat",
            payerId = "member_emma",
            payeeId = "member_alex_flat",
            amount = 3800.0,
            date = now - 2 * day,
            notes = "Utilities transfer"
        )
        insertSettlement(settlementFlat1)
        insertSettlement(settlementFlat2)

        // 3. Lifestyle Group: Alex net = -₹750 (Owe ₹750)
        val expLifeId = "exp_life_1"
        val expLife = Expense(
            id = expLifeId,
            groupId = "group_lifestyle",
            paidByMemberId = "member_michael",
            title = "Concert VIP Passes",
            totalAmount = 4500.0,
            category = "Entertainment",
            date = now - 4 * day,
            notes = "Live concert tickets",
            splitType = "EQUAL"
        )
        val splitsLife = SplitCalculator.calculateEqualSplits(expLifeId, 4500.0, lifestyleMembers.map { it.id })
        insertExpenseWithDetails(expLife, splitsLife, emptyList())

        val settlementLife = Settlement(
            id = "settlement_life_1",
            groupId = "group_lifestyle",
            payerId = "member_alex_life",
            payeeId = "member_michael",
            amount = 750.0,
            date = now - 2 * day,
            notes = "Partial concert payment"
        )
        insertSettlement(settlementLife)
    }
}
