package com.example.splitsphere.ui.group

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.splitsphere.data.local.UserSessionManager
import com.example.splitsphere.data.local.entity.Group
import com.example.splitsphere.data.local.entity.Member
import com.example.splitsphere.data.repository.SplitSphereRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class GroupItemUiModel(
    val group: Group,
    val memberCount: Int,
    val netBalance: Double,
    val userBalanceStatus: String
)

data class GroupListUiState(
    val groups: List<GroupItemUiModel> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val isCreateDialogOpen: Boolean = false
)

class GroupListViewModel(
    private val repository: SplitSphereRepository,
    private val userSessionManager: UserSessionManager
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _isCreateDialogOpen = MutableStateFlow(false)
    private val _isLoading = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<GroupListUiState> = combine(
        repository.getAllGroupsFlow(),
        _searchQuery,
        _isCreateDialogOpen,
        _isLoading,
        _error
    ) { groups, query, isDialogOpen, loading, error ->
        val filteredGroups = if (query.isBlank()) {
            groups
        } else {
            groups.filter {
                it.name.contains(query, ignoreCase = true) ||
                        it.description.contains(query, ignoreCase = true) ||
                        it.category.contains(query, ignoreCase = true)
            }
        }

        val itemModels = filteredGroups.map { group ->
            val members = repository.getMembersForGroup(group.id)
            val netBalances = repository.getNetBalancesForGroup(group.id)
            val currentUserMember = members.find { it.isCurrentUser } ?: members.firstOrNull()
            val userBalance = currentUserMember?.let { netBalances[it.id] } ?: 0.0

            val statusText = when {
                userBalance > 0.01 -> "You get back ${group.currency}%.2f".format(userBalance)
                userBalance < -0.01 -> "You owe ${group.currency}%.2f".format(-userBalance)
                else -> "Settled up"
            }

            GroupItemUiModel(
                group = group,
                memberCount = members.size,
                netBalance = userBalance,
                userBalanceStatus = statusText
            )
        }

        GroupListUiState(
            groups = itemModels,
            searchQuery = query,
            isLoading = loading,
            error = error,
            isCreateDialogOpen = isDialogOpen
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GroupListUiState(isLoading = true)
    )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun openCreateGroupDialog() {
        _isCreateDialogOpen.value = true
    }

    fun closeCreateGroupDialog() {
        _isCreateDialogOpen.value = false
    }

    fun createGroup(
        name: String,
        description: String,
        category: String,
        currency: String,
        memberNames: List<String>
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val groupId = UUID.randomUUID().toString()
                val group = Group(
                    id = groupId,
                    name = name.trim(),
                    description = description.trim(),
                    category = category.trim().ifEmpty { "General" },
                    currency = currency.trim().ifEmpty { "$" }
                )
                repository.insertGroup(group)

                val membersToInsert = mutableListOf<Member>()
                // Add current user as default member if list has non-current user entries or always first
                membersToInsert.add(
                    Member(
                        id = UUID.randomUUID().toString(),
                        groupId = groupId,
                        name = "You",
                        isCurrentUser = true
                    )
                )

                memberNames.filter { it.isNotBlank() && it.trim() != "You" }.forEach { mName ->
                    membersToInsert.add(
                        Member(
                            id = UUID.randomUUID().toString(),
                            groupId = groupId,
                            name = mName.trim(),
                            isCurrentUser = false
                        )
                    )
                }

                repository.insertMembers(membersToInsert)
                _isCreateDialogOpen.value = false
                _error.value = null
            } catch (e: Exception) {
                _error.value = e.localizedMessage ?: "Failed to create group"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteGroup(groupId: String) {
        viewModelScope.launch {
            try {
                repository.deleteGroupById(groupId)
            } catch (e: Exception) {
                _error.value = e.localizedMessage ?: "Failed to delete group"
            }
        }
    }

    fun clearError() {
        _error.value = null
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            try {
                userSessionManager.logout()
                onLoggedOut()
            } catch (e: Exception) {
                _error.value = e.localizedMessage ?: "Failed to log out"
            }
        }
    }
}
