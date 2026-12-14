package com.example.splitsphere.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "members",
    foreignKeys = [
        ForeignKey(
            entity = Group::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["groupId"])]
)
data class Member(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val groupId: String,
    val name: String,
    val email: String = "",
    val phoneNumber: String = "",
    val avatarUrl: String? = null,
    val isCurrentUser: Boolean = false
)
