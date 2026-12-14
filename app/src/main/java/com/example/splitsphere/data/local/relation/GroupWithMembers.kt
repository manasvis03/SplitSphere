package com.example.splitsphere.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.example.splitsphere.data.local.entity.Group
import com.example.splitsphere.data.local.entity.Member

data class GroupWithMembers(
    @Embedded val group: Group,
    @Relation(
        parentColumn = "id",
        entityColumn = "groupId"
    )
    val members: List<Member>
)
