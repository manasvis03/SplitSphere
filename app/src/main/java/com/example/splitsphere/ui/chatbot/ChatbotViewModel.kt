package com.example.splitsphere.ui.chatbot

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.splitsphere.data.repository.SplitSphereRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

data class ChatbotUiState(
    val messages: List<ChatMessage> = listOf(
        ChatMessage(
            text = "👋 Hello! I'm **SplitBot AI**, your smart spending assistant. Ask me anything about your expenses, categories, who owes money, or savings tips!",
            isUser = false
        )
    ),
    val inputMessage: String = "",
    val isLoading: Boolean = false
)

class ChatbotViewModel(
    private val repository: SplitSphereRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatbotUiState())
    val uiState: StateFlow<ChatbotUiState> = _uiState.asStateFlow()

    fun onInputMessageChange(message: String) {
        _uiState.update { it.copy(inputMessage = message) }
    }

    fun sendMessage(userText: String) {
        if (userText.isBlank()) return

        val userMessage = ChatMessage(text = userText, isUser = true)
        _uiState.update {
            it.copy(
                messages = it.messages + userMessage,
                inputMessage = "",
                isLoading = true
            )
        }

        viewModelScope.launch {
            val responseText = processUserQuery(userText.trim().lowercase())
            val aiMessage = ChatMessage(text = responseText, isUser = false)
            _uiState.update {
                it.copy(
                    messages = it.messages + aiMessage,
                    isLoading = false
                )
            }
        }
    }

    private suspend fun processUserQuery(query: String): String {
        return try {
            val expenses = repository.getAllExpensesWithDetails()
            val groups = repository.getAllGroups()
            val totalSpent = expenses.sumOf { it.expense.totalAmount }

            when {
                query.contains("hello") || query.contains("hi") || query.contains("hey") -> {
                    "Hello! I'm SplitBot AI. You can ask me questions like:\n• 'What did I spend on food?'\n• 'How much have I spent in total?'\n• 'Who owes me money?'\n• 'Give me saving tips'"
                }
                query.contains("food") || query.contains("eat") || query.contains("restaurant") || query.contains("drink") -> {
                    val foodExpenses = expenses.filter { it.expense.category.lowercase().contains("food") || it.expense.title.lowercase().contains("food") || it.expense.title.lowercase().contains("lunch") || it.expense.title.lowercase().contains("dinner") }
                    val foodTotal = foodExpenses.sumOf { it.expense.totalAmount }
                    if (foodExpenses.isNotEmpty()) {
                        "🍔 You have spent a total of **₹%.2f** across %d food & dining expenses. Your most recent food expense was '%s' (₹%.2f).".format(
                            foodTotal, foodExpenses.size, foodExpenses.first().expense.title, foodExpenses.first().expense.totalAmount
                        )
                    } else {
                        "🍔 You haven't logged any food expenses yet. Your total spending is ₹%.2f.".format(totalSpent)
                    }
                }
                query.contains("total") || query.contains("spent") || query.contains("spend") || query.contains("how much") -> {
                    val categoryMap = expenses.groupBy { it.expense.category.ifBlank { "General" } }
                        .mapValues { entry -> entry.value.sumOf { it.expense.totalAmount } }
                    val breakdownStr = categoryMap.entries.joinToString(", ") { "${it.key}: ₹%.2f".format(it.value) }
                    "💰 You have logged **%d groups** and a total of **₹%.2f** in expenses.\n\n**Category Breakdown:**\n$breakdownStr".format(
                        groups.size, totalSpent
                    )
                }
                query.contains("owe") || query.contains("debt") || query.contains("balance") || query.contains("who") -> {
                    var totalDebtsSummary = ""
                    for (group in groups) {
                        val simplifiedDebts = repository.getSimplifiedDebtsForGroup(group.id)
                        val members = repository.getMembersForGroup(group.id)
                        if (simplifiedDebts.isNotEmpty()) {
                            val debtsStr = simplifiedDebts.joinToString("\n") { debt ->
                                val from = members.find { it.id == debt.fromMemberId }?.name ?: "Someone"
                                val to = members.find { it.id == debt.toMemberId }?.name ?: "Someone"
                                "• $from owes $to: ₹%.2f".format(debt.amount)
                            }
                            totalDebtsSummary += "\n**Group: ${group.name}**\n$debtsStr\n"
                        }
                    }
                    if (totalDebtsSummary.isNotBlank()) {
                        "👥 **Active Group Debts & Settlements:**$totalDebtsSummary\nYou can settle these debts easily using UPI in the Group detail view!"
                    } else {
                        "👥 All balances are settled up across your %d groups! No outstanding debts found.".format(groups.size)
                    }
                }
                query.contains("tip") || query.contains("save") || query.contains("saving") || query.contains("report") -> {
                    "💡 **SplitBot AI Saving Tips:**\n1. Review your top spending category weekly to set practical budgets.\n2. Use the itemized receipt scanner when splitting restaurant bills so everyone pays precisely what they ordered.\n3. Settle UPI payments promptly to avoid ledger clutter."
                }
                else -> {
                    "🤖 I processed your query against your local expense ledger containing %d expenses (Total: ₹%.2f across %d groups). Try asking:\n• 'What did I spend on food?'\n• 'How much do I owe?'\n• 'Show total expenses'".format(
                        expenses.size, totalSpent, groups.size
                    )
                }
            }
        } catch (e: Exception) {
            "I encountered an error querying your expense data: ${e.localizedMessage}. Please try again!"
        }
    }
}
