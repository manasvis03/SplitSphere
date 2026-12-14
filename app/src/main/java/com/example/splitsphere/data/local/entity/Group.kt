package com.example.splitsphere.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "groups")
data class Group(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val category: String = "General",
    val currency: String = "$",
    val createdAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false
)
