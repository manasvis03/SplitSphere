package com.example.splitsphere.ui.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.splitsphere.data.local.entity.Group
import com.example.splitsphere.data.local.relation.ExpenseWithDetails
import com.example.splitsphere.data.repository.SplitSphereRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class TimeRange(val label: String) {
    ALL_TIME("All Time"),
    THIS_MONTH("This Month"),
    TODAY("Today"),
    LAST_30_DAYS("Last 30 Days"),
    LAST_3_MONTHS("Last 3 Months")
}

data class AnalyticsUiState(
    val isLoading: Boolean = false,
    val selectedTimeRange: TimeRange = TimeRange.ALL_TIME,
    val selectedGroupFilter: String? = null, // null = All Groups
    val availableGroups: List<Group> = emptyList(),
    val filteredExpenses: List<ExpenseWithDetails> = emptyList(),
    val totalSpending: Double = 0.0,
    val totalSpent: Double = 0.0, // alias for totalSpending
    val categoryBreakdown: Map<String, Double> = emptyMap(),
    val donutSlices: Map<String, Double> = emptyMap(), // alias for categoryBreakdown
    val categoryExpenses: Map<String, List<ExpenseWithDetails>> = emptyMap(),
    val monthlyTrends: Map<String, Double> = emptyMap(),
    val barGraphData: Map<String, Double> = emptyMap(), // alias for monthlyTrends
    val spendingTrajectory: List<Pair<Long, Double>> = emptyList(),
    val trendlinePoints: List<Pair<Long, Double>> = emptyList(), // alias for spendingTrajectory
    val aiReport: String = "",
    val savingTips: List<String> = emptyList(),
    val error: String? = null
)

class AnalyticsViewModel(
    private val repository: SplitSphereRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AnalyticsUiState())
    val uiState: StateFlow<AnalyticsUiState> = _uiState.asStateFlow()

    private var allExpensesCache: List<ExpenseWithDetails> = emptyList()

    init {
        loadAnalyticsData()
    }

    fun loadAnalyticsData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val groups = repository.getAllGroups()
                val expenses = repository.getAllExpensesWithDetails()
                allExpensesCache = expenses

                _uiState.update { state ->
                    state.copy(
                        availableGroups = groups,
                        isLoading = false
                    )
                }
                recomputeMetrics()
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.localizedMessage ?: "Failed to load analytics") }
            }
        }
    }

    fun setTimeRange(timeRange: TimeRange) {
        _uiState.update { it.copy(selectedTimeRange = timeRange) }
        recomputeMetrics()
    }

    fun setGroupFilter(groupId: String?) {
        _uiState.update { it.copy(selectedGroupFilter = groupId) }
        recomputeMetrics()
    }

    private fun recomputeMetrics() {
        try {
            val currentState = _uiState.value
            val timeRange = currentState.selectedTimeRange
            val groupIdFilter = currentState.selectedGroupFilter

            val currentTime = System.currentTimeMillis()
            val calendar = Calendar.getInstance()

            val filteredByTime = allExpensesCache.filter { ew ->
                val expenseDate = ew.expense.date
                when (timeRange) {
                    TimeRange.ALL_TIME -> true
                    TimeRange.THIS_MONTH -> {
                        calendar.timeInMillis = currentTime
                        val curYear = calendar.get(Calendar.YEAR)
                        val curMonth = calendar.get(Calendar.MONTH)
                        calendar.timeInMillis = expenseDate
                        calendar.get(Calendar.YEAR) == curYear && calendar.get(Calendar.MONTH) == curMonth
                    }
                    TimeRange.TODAY -> {
                        calendar.timeInMillis = currentTime
                        val curYear = calendar.get(Calendar.YEAR)
                        val curMonth = calendar.get(Calendar.MONTH)
                        val curDay = calendar.get(Calendar.DAY_OF_MONTH)
                        calendar.timeInMillis = expenseDate
                        calendar.get(Calendar.YEAR) == curYear &&
                                calendar.get(Calendar.MONTH) == curMonth &&
                                calendar.get(Calendar.DAY_OF_MONTH) == curDay
                    }
                    TimeRange.LAST_30_DAYS -> {
                        expenseDate >= currentTime - (30L * 24 * 60 * 60 * 1000)
                    }
                    TimeRange.LAST_3_MONTHS -> {
                        expenseDate >= currentTime - (90L * 24 * 60 * 60 * 1000)
                    }
                }
            }

            val filteredExpenses = if (!groupIdFilter.isNullOrBlank()) {
                filteredByTime.filter { it.expense.groupId == groupIdFilter }
            } else {
                filteredByTime
            }

            val totalSpending = filteredExpenses.sumOf { it.expense.totalAmount }

            // Category breakdown
            val categoryMap = mutableMapOf<String, Double>()
            val categoryExpMap = mutableMapOf<String, MutableList<ExpenseWithDetails>>()
            filteredExpenses.forEach { ew ->
                val expense = ew.expense
                val cat = expense.category.ifBlank { "General" }
                categoryMap[cat] = (categoryMap[cat] ?: 0.0) + expense.totalAmount
                categoryExpMap.getOrPut(cat) { mutableListOf() }.add(ew)
            }
            val sortedCategories = categoryMap.entries
                .sortedByDescending { it.value }
                .associate { it.key to it.value }

            // Monthly trends / Bar graph data
            val monthFormat = SimpleDateFormat("MMM yyyy", Locale.getDefault())
            val sortedExpensesForMonthly = filteredExpenses.sortedBy { it.expense.date }
            val monthlyMap = LinkedHashMap<String, Double>()
            sortedExpensesForMonthly.forEach { ew ->
                val expense = ew.expense
                val monthStr = monthFormat.format(Date(expense.date))
                monthlyMap[monthStr] = (monthlyMap[monthStr] ?: 0.0) + expense.totalAmount
            }

            // Spending Trajectory / Trendline points (Cumulative over sorted dates)
            var runningTotal = 0.0
            val trajectory = sortedExpensesForMonthly.map { ew ->
                val expense = ew.expense
                runningTotal += expense.totalAmount
                expense.date to runningTotal
            }

            // AI Financial Report & Tips
            val topCategory = sortedCategories.entries.firstOrNull()
            val topCatName = topCategory?.key ?: "General"
            val topCatAmount = topCategory?.value ?: 0.0
            val topCatPercentage = if (totalSpending > 0) (topCatAmount / totalSpending) * 100 else 0.0

            val reportBuilder = StringBuilder()
            reportBuilder.append("📊 AI Financial Health Report:\n")
            if (filteredExpenses.isEmpty()) {
                reportBuilder.append("No expenses found for the selected filter. Try changing the time range or group filter, or add new expenses to unlock AI spending insights!")
            } else {
                reportBuilder.append("You have spent a total of ₹${String.format(Locale.US, "%.2f", totalSpending)} across ${filteredExpenses.size} expenses. ")
                reportBuilder.append("Your top spending category is $topCatName, accounting for ${String.format(Locale.US, "%.1f", topCatPercentage)}%% (₹${String.format(Locale.US, "%.2f", topCatAmount)}) of your expenditure.")
            }

            val tips = mutableListOf<String>()
            if (filteredExpenses.isNotEmpty()) {
                if (topCatPercentage > 40.0) {
                    tips.add("💡 High $topCatName Allocation: $topCatName makes up over 40%% of your spending. Setting a budget cap can save approx. ₹${String.format(Locale.US, "%.2f", topCatAmount * 0.2)} monthly.")
                }
                tips.add("💡 Itemized Receipt Scanning: Use SplitBot camera scanner on receipts to ensure accurate item splits and prevent hidden unallocated costs.")
                tips.add("💡 Regular Settlements: Settle pending group debts promptly to maintain healthy financial relationships with friends.")
                tips.add("💡 50/30/20 Rule: Allocate 50%% of income to needs, 30%% to wants, and 20%% to savings and debt settlement.")
            } else {
                tips.add("💡 Add expenses across your groups to receive personalized AI financial tips!")
            }

            _uiState.update {
                it.copy(
                    filteredExpenses = filteredExpenses,
                    totalSpending = totalSpending,
                    totalSpent = totalSpending,
                    categoryBreakdown = sortedCategories,
                    donutSlices = sortedCategories,
                    categoryExpenses = categoryExpMap,
                    monthlyTrends = monthlyMap,
                    barGraphData = monthlyMap,
                    spendingTrajectory = trajectory,
                    trendlinePoints = trajectory,
                    aiReport = reportBuilder.toString(),
                    savingTips = tips,
                    error = null
                )
            }
        } catch (e: Exception) {
            _uiState.update { it.copy(error = e.localizedMessage ?: "Error computing analytics metrics") }
        }
    }
}
