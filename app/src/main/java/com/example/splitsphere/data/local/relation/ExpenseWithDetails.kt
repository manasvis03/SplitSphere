package com.example.splitsphere.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.example.splitsphere.data.local.entity.Expense
import com.example.splitsphere.data.local.entity.ExpenseItem
import com.example.splitsphere.data.local.entity.ExpenseSplit
import com.example.splitsphere.data.local.entity.Member

data class ExpenseWithDetails(
    @Embedded val expense: Expense,
    @Relation(
        parentColumn = "paidByMemberId",
        entityColumn = "id"
    )
    val paidByMember: Member?,
    @Relation(
        parentColumn = "id",
        entityColumn = "expenseId"
    )
    val splits: List<ExpenseSplit>,
    @Relation(
        parentColumn = "id",
        entityColumn = "expenseId"
    )
    val items: List<ExpenseItem>
)
