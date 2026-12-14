package com.example.splitsphere.ui.group

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.splitsphere.data.local.entity.Member
import com.example.splitsphere.data.local.relation.GroupWithDetails
import com.example.splitsphere.data.repository.SplitSphereRepository
import com.example.splitsphere.domain.model.SimplifiedDebt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class GroupDetailUiState(
    val groupWithDetails: GroupWithDetails? = null,
    val netBalances: Map<String, Double> = emptyMap(),
    val simplifiedDebts: List<SimplifiedDebt> = emptyList(),
    val selectedTab: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null,
    val isAddMemberDialogOpen: Boolean = false
)

class GroupDetailViewModel(
    private val repository: SplitSphereRepository
) : ViewModel() {

    private val _groupId = MutableStateFlow("")
    private val _selectedTab = MutableStateFlow(0)
    private val _isAddMemberDialogOpen = MutableStateFlow(false)
    private val _isLoading = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<GroupDetailUiState> = combine(
        _groupId,
        _selectedTab,
        _isAddMemberDialogOpen,
        _isLoading,
        _error
    ) { groupId, tab, isDialogOpen, loading, error ->
        if (groupId.isBlank()) {
            GroupDetailUiState(isLoading = loading, error = error)
        } else {
            val details = repository.getGroupWithDetails(groupId)
            val balances = repository.getNetBalancesForGroup(groupId)
            val debts = repository.getSimplifiedDebtsForGroup(groupId)

            GroupDetailUiState(
                groupWithDetails = details,
                netBalances = balances,
                simplifiedDebts = debts,
                selectedTab = tab,
                isLoading = loading,
                error = error,
                isAddMemberDialogOpen = isDialogOpen
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GroupDetailUiState(isLoading = true)
    )

    fun loadGroup(groupId: String) {
        _groupId.value = groupId
    }

    fun selectTab(tabIndex: Int) {
        _selectedTab.value = tabIndex
    }

    fun openAddMemberDialog() {
        _isAddMemberDialogOpen.value = true
    }

    fun closeAddMemberDialog() {
        _isAddMemberDialogOpen.value = false
    }

    fun addMember(name: String, email: String = "", phone: String = "") {
        val currentGroupId = _groupId.value
        if (name.isBlank() || currentGroupId.isBlank()) return

        viewModelScope.launch {
            _isLoading.value = true
            try {
                val newMember = Member(
                    id = UUID.randomUUID().toString(),
                    groupId = currentGroupId,
                    name = name.trim(),
                    email = email.trim(),
                    phoneNumber = phone.trim()
                )
                repository.insertMember(newMember)
                _isAddMemberDialogOpen.value = false
                _error.value = null
            } catch (e: Exception) {
                _error.value = e.localizedMessage ?: "Failed to add member"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteMember(memberId: String) {
        viewModelScope.launch {
            try {
                repository.deleteMemberById(memberId)
            } catch (e: Exception) {
                _error.value = e.localizedMessage ?: "Failed to delete member"
            }
        }
    }

    fun deleteExpense(expenseId: String) {
        viewModelScope.launch {
            try {
                repository.deleteExpense(expenseId)
            } catch (e: Exception) {
                _error.value = e.localizedMessage ?: "Failed to delete expense"
            }
        }
    }

    fun deleteSettlement(settlementId: String) {
        viewModelScope.launch {
            try {
                repository.deleteSettlement(settlementId)
            } catch (e: Exception) {
                _error.value = e.localizedMessage ?: "Failed to delete settlement"
            }
        }
    }

    fun clearError() {
        _error.value = null
    }
}
