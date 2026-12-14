package com.example.splitsphere.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.splitsphere.data.local.UserSessionManager
import com.example.splitsphere.data.local.UserProfile
import com.example.splitsphere.data.local.relation.ExpenseWithDetails
import com.example.splitsphere.data.local.entity.Group
import com.example.splitsphere.data.repository.SplitSphereRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val userProfile: UserProfile = UserProfile("", "", "", ""),
    val totalOwed: Double = 0.0,
    val totalOwe: Double = 0.0,
    val netBalance: Double = 0.0,
    val groups: List<Group> = emptyList(),
    val recentExpenses: List<ExpenseWithDetails> = emptyList(),
    val isLoading: Boolean = false
)

class HomeViewModel(
    private val repository: SplitSphereRepository,
    userSessionManager: UserSessionManager
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        userSessionManager.userProfileFlow,
        repository.getAllGroupsFlow(),
        repository.getAllExpensesWithDetailsFlow()
    ) { profile, groups, expenses ->
        var owed = 0.0
        var owe = 0.0

        for (group in groups) {
            val netBalances = repository.getNetBalancesForGroup(group.id)
            val members = repository.getMembersForGroup(group.id)
            val currentMember = members.find { it.isCurrentUser || it.name.equals(profile.name, ignoreCase = true) }
            val bal = if (currentMember != null) {
                netBalances[currentMember.id] ?: 0.0
            } else {
                netBalances.values.firstOrNull() ?: 0.0
            }

            if (bal > 0.01) owed += bal
            else if (bal < -0.01) owe += (-bal)
        }

        val net = owed - owe
        val sortedExpenses = expenses.sortedByDescending { it.expense.date }.take(5)

        HomeUiState(
            userProfile = profile,
            totalOwed = owed,
            totalOwe = owe,
            netBalance = net,
            groups = groups,
            recentExpenses = sortedExpenses,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(isLoading = true)
    )
}
