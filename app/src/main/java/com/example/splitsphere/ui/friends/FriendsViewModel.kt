package com.example.splitsphere.ui.friends

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.splitsphere.data.repository.SplitSphereRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FriendUiModel(
    val id: String,
    val name: String,
    val netBalance: Double,
    val groupNames: List<String>
)

data class FriendsUiState(
    val friends: List<FriendUiModel> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val isAddFriendDialogOpen: Boolean = false,
    val error: String? = null
)

class FriendsViewModel(
    private val repository: SplitSphereRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _isAddFriendDialogOpen = MutableStateFlow(false)
    private val _isLoading = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<FriendsUiState> = combine(
        repository.getAllGroupsFlow(),
        _searchQuery,
        _isAddFriendDialogOpen,
        _isLoading,
        _error
    ) { groups, query, isDialogOpen, loading, error ->
        val friendMap = mutableMapOf<String, FriendUiModel>()

        for (group in groups) {
            val members = repository.getMembersForGroup(group.id)
            val netBalances = repository.getNetBalancesForGroup(group.id)

            for (member in members) {
                if (member.isCurrentUser) continue
                val balance = netBalances[member.id] ?: 0.0
                val existing = friendMap[member.name.lowercase()]

                if (existing != null) {
                    friendMap[member.name.lowercase()] = existing.copy(
                        netBalance = existing.netBalance + balance,
                        groupNames = (existing.groupNames + group.name).distinct()
                    )
                } else {
                    friendMap[member.name.lowercase()] = FriendUiModel(
                        id = member.id,
                        name = member.name,
                        netBalance = balance,
                        groupNames = listOf(group.name)
                    )
                }
            }
        }

        val allFriends = friendMap.values.toList()
        val filtered = if (query.isBlank()) {
            allFriends
        } else {
            allFriends.filter { it.name.contains(query, ignoreCase = true) }
        }

        FriendsUiState(
            friends = filtered,
            searchQuery = query,
            isLoading = loading,
            isAddFriendDialogOpen = isDialogOpen,
            error = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FriendsUiState(isLoading = true)
    )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun openAddFriendDialog() {
        _isAddFriendDialogOpen.value = true
    }

    fun closeAddFriendDialog() {
        _isAddFriendDialogOpen.value = false
    }

    fun addFriend(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            try {
                // If user wants to add a friend, we can add them to the first group or create a general group if needed
                val groups = repository.getAllGroups()
                val targetGroup = groups.firstOrNull()
                if (targetGroup != null) {
                    val newMember = com.example.splitsphere.data.local.entity.Member(
                        id = java.util.UUID.randomUUID().toString(),
                        groupId = targetGroup.id,
                        name = name.trim(),
                        isCurrentUser = false
                    )
                    repository.insertMember(newMember)
                } else {
                    // Create default group
                    val newGroup = com.example.splitsphere.data.local.entity.Group(
                        id = java.util.UUID.randomUUID().toString(),
                        name = "Friends",
                        description = "General Friends",
                        category = "Personal",
                        currency = "₹"
                    )
                    repository.insertGroup(newGroup)
                    val currentUser = com.example.splitsphere.data.local.entity.Member(
                        id = java.util.UUID.randomUUID().toString(),
                        groupId = newGroup.id,
                        name = "You",
                        isCurrentUser = true
                    )
                    val newMember = com.example.splitsphere.data.local.entity.Member(
                        id = java.util.UUID.randomUUID().toString(),
                        groupId = newGroup.id,
                        name = name.trim(),
                        isCurrentUser = false
                    )
                    repository.insertMembers(listOf(currentUser, newMember))
                }
                _isAddFriendDialogOpen.value = false
            } catch (e: Exception) {
                _error.value = e.localizedMessage ?: "Failed to add friend"
            }
        }
    }

    fun clearError() {
        _error.value = null
    }
}
