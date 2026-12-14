package com.example.splitsphere.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.example.splitsphere.data.local.entity.Expense
import com.example.splitsphere.data.local.entity.Group
import com.example.splitsphere.data.local.entity.Member
import com.example.splitsphere.data.local.entity.Settlement

data class GroupWithDetails(
    @Embedded val group: Group,
    @Relation(
        parentColumn = "id",
        entityColumn = "groupId"
    )
    val members: List<Member>,
    @Relation(
        parentColumn = "id",
        entityColumn = "groupId"
    )
    val expenses: List<Expense>,
    @Relation(
        parentColumn = "id",
        entityColumn = "groupId"
    )
    val settlements: List<Settlement>
)
