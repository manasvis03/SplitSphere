package com.example.splitsphere.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.splitsphere.data.local.entity.Expense
import com.example.splitsphere.data.local.relation.ExpenseWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: Expense)

    @Update
    suspend fun updateExpense(expense: Expense)

    @Delete
    suspend fun deleteExpense(expense: Expense)

    @Query("DELETE FROM expenses WHERE id = :expenseId")
    suspend fun deleteExpenseById(expenseId: String)

    @Query("SELECT * FROM expenses WHERE id = :expenseId")
    suspend fun getExpenseById(expenseId: String): Expense?

    @Transaction
    @Query("SELECT * FROM expenses WHERE id = :expenseId")
    suspend fun getExpenseWithDetails(expenseId: String): ExpenseWithDetails?

    @Transaction
    @Query("SELECT * FROM expenses WHERE id = :expenseId")
    fun getExpenseWithDetailsFlow(expenseId: String): Flow<ExpenseWithDetails?>

    @Transaction
    @Query("SELECT * FROM expenses WHERE groupId = :groupId ORDER BY date DESC")
    fun getExpensesWithDetailsForGroupFlow(groupId: String): Flow<List<ExpenseWithDetails>>

    @Transaction
    @Query("SELECT * FROM expenses WHERE groupId = :groupId ORDER BY date DESC")
    suspend fun getExpensesWithDetailsForGroup(groupId: String): List<ExpenseWithDetails>

    @Query("SELECT * FROM expenses WHERE groupId = :groupId ORDER BY date DESC")
    fun getExpensesForGroupFlow(groupId: String): Flow<List<Expense>>

    @Query("SELECT * FROM expenses WHERE groupId = :groupId ORDER BY date DESC")
    suspend fun getExpensesForGroup(groupId: String): List<Expense>

    @Transaction
    @Query("SELECT * FROM expenses ORDER BY date DESC")
    fun getAllExpensesWithDetailsFlow(): Flow<List<ExpenseWithDetails>>

    @Transaction
    @Query("SELECT * FROM expenses ORDER BY date DESC")
    suspend fun getAllExpensesWithDetails(): List<ExpenseWithDetails>
}
