package com.example.splitsphere.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.splitsphere.data.local.entity.ExpenseItem
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseItemDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<ExpenseItem>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: ExpenseItem)

    @Query("DELETE FROM expense_items WHERE expenseId = :expenseId")
    suspend fun deleteItemsForExpense(expenseId: String)

    @Query("SELECT * FROM expense_items WHERE expenseId = :expenseId")
    suspend fun getItemsForExpense(expenseId: String): List<ExpenseItem>

    @Query("SELECT * FROM expense_items WHERE expenseId = :expenseId")
    fun getItemsForExpenseFlow(expenseId: String): Flow<List<ExpenseItem>>
}
