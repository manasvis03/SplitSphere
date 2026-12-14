package com.example.splitsphere.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = Group::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Member::class,
            parentColumns = ["id"],
            childColumns = ["paidByMemberId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["groupId"]),
        Index(value = ["paidByMemberId"])
    ]
)
data class Expense(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val groupId: String,
    val paidByMemberId: String,
    val title: String,
    val totalAmount: Double,
    val category: String = "General",
    val date: Long = System.currentTimeMillis(),
    val receiptImagePath: String? = null,
    val notes: String = "",
    val splitType: String = "EQUAL"
)
