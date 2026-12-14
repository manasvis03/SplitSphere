package com.example.splitsphere.ui.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.splitsphere.data.local.relation.ExpenseWithDetails
import com.example.splitsphere.data.local.entity.Settlement
import com.example.splitsphere.data.repository.SplitSphereRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

sealed class ActivityItem(val timestamp: Long) {
    data class ExpenseActivity(val expenseWithDetails: ExpenseWithDetails, val groupName: String) : ActivityItem(expenseWithDetails.expense.date)
    data class SettlementActivity(val settlement: Settlement, val groupName: String, val payerName: String, val payeeName: String) : ActivityItem(settlement.date)
}

data class ActivityUiState(
    val activities: List<ActivityItem> = emptyList(),
    val filterType: String = "ALL", // ALL, EXPENSES, SETTLEMENTS
    val isLoading: Boolean = false
)

class ActivityViewModel(
    private val repository: SplitSphereRepository
) : ViewModel() {

    private val _filterType = MutableStateFlow("ALL")

    val uiState: StateFlow<ActivityUiState> = combine(
        repository.getAllGroupsFlow(),
        _filterType
    ) { groups, filter ->
        val allActivities = mutableListOf<ActivityItem>()

        for (group in groups) {
            val expenses = repository.getExpensesWithDetailsForGroup(group.id)
            val settlements = repository.getSettlementsForGroup(group.id)
            val members = repository.getMembersForGroup(group.id).associateBy { it.id }

            expenses.forEach { exp ->
                allActivities.add(ActivityItem.ExpenseActivity(exp, group.name))
            }
            settlements.forEach { setl ->
                val payer = members[setl.payerId]?.name ?: "Someone"
                val payee = members[setl.payeeId]?.name ?: "Someone"
                allActivities.add(ActivityItem.SettlementActivity(setl, group.name, payer, payee))
            }
        }

        val sorted = allActivities.sortedByDescending { it.timestamp }
        val filtered = when (filter) {
            "EXPENSES" -> sorted.filter { it is ActivityItem.ExpenseActivity }
            "SETTLEMENTS" -> sorted.filter { it is ActivityItem.SettlementActivity }
            else -> sorted
        }

        ActivityUiState(
            activities = filtered,
            filterType = filter,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ActivityUiState(isLoading = true)
    )

    fun setFilterType(filter: String) {
        _filterType.value = filter
    }
}
