package com.example.splitsphere.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "settlements",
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
            childColumns = ["payerId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Member::class,
            parentColumns = ["id"],
            childColumns = ["payeeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["groupId"]),
        Index(value = ["payerId"]),
        Index(value = ["payeeId"])
    ]
)
data class Settlement(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val groupId: String,
    val payerId: String,
    val payeeId: String,
    val amount: Double,
    val date: Long = System.currentTimeMillis(),
    val notes: String = ""
)
