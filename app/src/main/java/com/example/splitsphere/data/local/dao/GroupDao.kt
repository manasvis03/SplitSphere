package com.example.splitsphere.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.splitsphere.data.local.entity.Group
import com.example.splitsphere.data.local.relation.GroupWithDetails
import com.example.splitsphere.data.local.relation.GroupWithMembers
import kotlinx.coroutines.flow.Flow

@Dao
interface GroupDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: Group)

    @Update
    suspend fun updateGroup(group: Group)

    @Delete
    suspend fun deleteGroup(group: Group)

    @Query("DELETE FROM groups WHERE id = :groupId")
    suspend fun deleteGroupById(groupId: String)

    @Query("SELECT * FROM groups WHERE id = :groupId")
    suspend fun getGroupById(groupId: String): Group?

    @Query("SELECT * FROM groups WHERE id = :groupId")
    fun getGroupByIdFlow(groupId: String): Flow<Group?>

    @Query("DELETE FROM groups")
    suspend fun deleteAllGroups()

    @Query("SELECT * FROM groups WHERE isArchived = 0 ORDER BY createdAt DESC")
    fun getAllGroupsFlow(): Flow<List<Group>>

    @Query("SELECT * FROM groups WHERE isArchived = 0 ORDER BY createdAt DESC")
    suspend fun getAllGroups(): List<Group>

    @Transaction
    @Query("SELECT * FROM groups WHERE id = :groupId")
    fun getGroupWithMembersFlow(groupId: String): Flow<GroupWithMembers?>

    @Transaction
    @Query("SELECT * FROM groups WHERE id = :groupId")
    fun getGroupWithDetailsFlow(groupId: String): Flow<GroupWithDetails?>

    @Transaction
    @Query("SELECT * FROM groups WHERE id = :groupId")
    suspend fun getGroupWithDetails(groupId: String): GroupWithDetails?
}
