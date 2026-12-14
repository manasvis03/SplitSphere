package com.example.splitsphere.ui.expense

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.splitsphere.data.local.entity.Expense
import com.example.splitsphere.data.local.entity.ExpenseItem
import com.example.splitsphere.data.local.entity.ExpenseSplit
import com.example.splitsphere.data.local.entity.Member
import com.example.splitsphere.data.repository.SplitSphereRepository
import com.example.splitsphere.domain.model.ParsedReceipt
import com.example.splitsphere.domain.receipt.ReceiptScannerService
import com.example.splitsphere.domain.split.ItemizedSplitAllocator
import com.example.splitsphere.domain.split.SplitCalculator
import com.example.splitsphere.domain.split.TaxTipSplitMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class AddExpenseUiState(
    val groupId: String = "",
    val members: List<Member> = emptyList(),
    val title: String = "",
    val totalAmount: String = "",
    val category: String = "General",
    val paidByMemberId: String = "",
    val notes: String = "",
    val splitType: String = "EQUAL",
    val exactAmounts: Map<String, String> = emptyMap(),
    val percentages: Map<String, String> = emptyMap(),
    val shares: Map<String, String> = emptyMap(),
    val selectedMemberIds: Set<String> = emptySet(),
    val items: List<ExpenseItem> = emptyList(),
    val taxAmount: String = "0.00",
    val tipAmount: String = "0.00",
    val taxTipSplitMode: TaxTipSplitMode = TaxTipSplitMode.PROPORTIONAL,
    val isScanning: Boolean = false,
    val scannedReceipt: ParsedReceipt? = null,
    val showReceiptScannerSheet: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSaveSuccess: Boolean = false
)

class AddExpenseViewModel(
    private val repository: SplitSphereRepository,
    private val receiptScannerService: ReceiptScannerService
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddExpenseUiState())
    val uiState: StateFlow<AddExpenseUiState> = _uiState.asStateFlow()

    fun loadGroup(groupId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, groupId = groupId) }
            try {
                val members = repository.getMembersForGroup(groupId)
                val defaultPayer = members.find { it.isCurrentUser }?.id ?: members.firstOrNull()?.id ?: ""
                val allMemberIds = members.map { it.id }.toSet()

                _uiState.update { state ->
                    state.copy(
                        members = members,
                        paidByMemberId = defaultPayer,
                        selectedMemberIds = allMemberIds,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.localizedMessage) }
            }
        }
    }

    fun onTitleChange(title: String) {
        _uiState.update { it.copy(title = title) }
    }

    fun onTotalAmountChange(amount: String) {
        _uiState.update { it.copy(totalAmount = amount) }
    }

    fun onCategoryChange(category: String) {
        _uiState.update { it.copy(category = category) }
    }

    fun onPaidByMemberChange(memberId: String) {
        _uiState.update { it.copy(paidByMemberId = memberId) }
    }

    fun onNotesChange(notes: String) {
        _uiState.update { it.copy(notes = notes) }
    }

    fun onSplitTypeChange(splitType: String) {
        _uiState.update { it.copy(splitType = splitType) }
    }

    fun onExactAmountChange(memberId: String, amount: String) {
        _uiState.update { state ->
            val updated = state.exactAmounts.toMutableMap()
            updated[memberId] = amount
            state.copy(exactAmounts = updated)
        }
    }

    fun onPercentageChange(memberId: String, percentage: String) {
        _uiState.update { state ->
            val updated = state.percentages.toMutableMap()
            updated[memberId] = percentage
            state.copy(percentages = updated)
        }
    }

    fun onShareChange(memberId: String, share: String) {
        _uiState.update { state ->
            val updated = state.shares.toMutableMap()
            updated[memberId] = share
            state.copy(shares = updated)
        }
    }

    fun toggleMemberSelection(memberId: String) {
        _uiState.update { state ->
            val updated = state.selectedMemberIds.toMutableSet()
            if (memberId in updated) {
                if (updated.size > 1) updated.remove(memberId)
            } else {
                updated.add(memberId)
            }
            state.copy(selectedMemberIds = updated)
        }
    }

    fun openReceiptScanner() {
        _uiState.update { it.copy(showReceiptScannerSheet = true) }
    }

    fun closeReceiptScanner() {
        _uiState.update { it.copy(showReceiptScannerSheet = false) }
    }

    fun scanReceiptBitmap(bitmap: Bitmap) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, error = null) }
            val result = receiptScannerService.scanReceipt(bitmap)
            result.onSuccess { parsed ->
                applyParsedReceipt(parsed)
            }.onFailure { err ->
                _uiState.update { it.copy(isScanning = false, error = err.localizedMessage ?: "Failed to scan receipt") }
            }
        }
    }

    fun scanReceiptUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, error = null) }
            val result = receiptScannerService.scanReceipt(context, uri)
            result.onSuccess { parsed ->
                applyParsedReceipt(parsed)
            }.onFailure { err ->
                _uiState.update { it.copy(isScanning = false, error = err.localizedMessage ?: "Failed to scan receipt") }
            }
        }
    }

    fun scanDemoReceipt() {
        val demoReceipt = ParsedReceipt(
            merchantName = "The Grand Gourmet Bistro",
            totalAmount = 2850.00,
            taxAmount = 250.00,
            tipAmount = 300.00,
            lineItems = listOf(
                com.example.splitsphere.domain.model.ParsedReceiptItem(name = "Truffle Mushroom Pasta", price = 950.00),
                com.example.splitsphere.domain.model.ParsedReceiptItem(name = "Woodfired Margherita Pizza", price = 750.00),
                com.example.splitsphere.domain.model.ParsedReceiptItem(name = "Crispy Garlic Bread with Cheese", price = 350.00),
                com.example.splitsphere.domain.model.ParsedReceiptItem(name = "Artisanal Berry Mojito", price = 500.00)
            )
        )
        applyParsedReceipt(demoReceipt)
    }

    private fun applyParsedReceipt(parsed: ParsedReceipt) {
        val expenseId = UUID.randomUUID().toString()
        val allMemberIds = _uiState.value.members.map { it.id }
        val items = ItemizedSplitAllocator.convertParsedItemsToExpenseItems(
            expenseId = expenseId,
            parsedItems = parsed.lineItems
        )

        _uiState.update { state ->
            val updatedTitle = parsed.merchantName?.ifBlank { state.title } ?: state.title
            val updatedTotal = parsed.totalAmount?.let { "%.2f".format(it) } ?: state.totalAmount
            val updatedTax = parsed.taxAmount?.let { "%.2f".format(it) } ?: state.taxAmount
            val updatedTip = parsed.tipAmount?.let { "%.2f".format(it) } ?: state.tipAmount

            val newSplitType = if (items.isNotEmpty()) "ITEMIZED" else state.splitType

            state.copy(
                isScanning = false,
                scannedReceipt = parsed,
                title = if (updatedTitle.isNotBlank()) updatedTitle else "Receipt Expense",
                totalAmount = updatedTotal,
                taxAmount = updatedTax,
                tipAmount = updatedTip,
                items = items,
                splitType = newSplitType,
                showReceiptScannerSheet = false
            )
        }
    }

    fun addItemToReceipt(name: String, priceStr: String) {
        val price = priceStr.toDoubleOrNull() ?: return
        if (name.isBlank() || price <= 0.0) return

        val expenseId = UUID.randomUUID().toString()
        val allMemberIds = _uiState.value.members.map { it.id }
        val newItem = ExpenseItem(
            id = UUID.randomUUID().toString(),
            expenseId = expenseId,
            name = name.trim(),
            price = price,
            assignedMemberIds = allMemberIds
        )

        _uiState.update { state ->
            val updatedItems = state.items + newItem
            val itemsSubtotal = updatedItems.sumOf { it.price }
            val tax = state.taxAmount.toDoubleOrNull() ?: 0.0
            val tip = state.tipAmount.toDoubleOrNull() ?: 0.0
            val newTotal = "%.2f".format(itemsSubtotal + tax + tip)

            state.copy(
                items = updatedItems,
                totalAmount = newTotal
            )
        }
    }

    fun removeItemFromReceipt(itemId: String) {
        _uiState.update { state ->
            val updatedItems = state.items.filterNot { it.id == itemId }
            val itemsSubtotal = updatedItems.sumOf { it.price }
            val tax = state.taxAmount.toDoubleOrNull() ?: 0.0
            val tip = state.tipAmount.toDoubleOrNull() ?: 0.0
            val newTotal = "%.2f".format(itemsSubtotal + tax + tip)

            state.copy(
                items = updatedItems,
                totalAmount = newTotal
            )
        }
    }

    fun toggleItemMemberAssignment(itemId: String, memberId: String) {
        _uiState.update { state ->
            val updatedItems = ItemizedSplitAllocator.toggleMemberAssignment(state.items, itemId, memberId)
            state.copy(items = updatedItems)
        }
    }

    fun updateTaxAndTip(taxStr: String, tipStr: String) {
        _uiState.update { state ->
            val tax = taxStr.toDoubleOrNull() ?: 0.0
            val tip = tipStr.toDoubleOrNull() ?: 0.0
            val itemsSubtotal = state.items.sumOf { it.price }
            val newTotal = if (state.splitType == "ITEMIZED") {
                "%.2f".format(itemsSubtotal + tax + tip)
            } else state.totalAmount

            state.copy(
                taxAmount = taxStr,
                tipAmount = tipStr,
                totalAmount = newTotal
            )
        }
    }

    fun updateTaxTipMode(mode: TaxTipSplitMode) {
        _uiState.update { it.copy(taxTipSplitMode = mode) }
    }

    fun saveExpense() {
        val state = _uiState.value
        val title = state.title.trim()
        val total = state.totalAmount.toDoubleOrNull() ?: 0.0

        if (title.isBlank()) {
            _uiState.update { it.copy(error = "Expense title cannot be empty") }
            return
        }
        if (total <= 0.0) {
            _uiState.update { it.copy(error = "Expense total must be greater than 0") }
            return
        }
        if (state.paidByMemberId.isBlank()) {
            _uiState.update { it.copy(error = "Please select who paid for the expense") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val expenseId = UUID.randomUUID().toString()
                val expense = Expense(
                    id = expenseId,
                    groupId = state.groupId,
                    paidByMemberId = state.paidByMemberId,
                    title = title,
                    totalAmount = total,
                    category = state.category,
                    notes = state.notes,
                    splitType = state.splitType
                )

                val allMemberIds = state.members.map { it.id }
                val splits: List<ExpenseSplit> = when (state.splitType) {
                    "EQUAL" -> {
                        val activeMembers = state.selectedMemberIds.toList().ifEmpty { allMemberIds }
                        SplitCalculator.calculateEqualSplits(expenseId, total, activeMembers)
                    }
                    "EXACT" -> {
                        val exactMap = state.exactAmounts.mapValues { it.value.toDoubleOrNull() ?: 0.0 }
                        val sumExact = exactMap.values.sum()
                        if (Math.abs(sumExact - total) > 0.05) {
                            _uiState.update { it.copy(isLoading = false, error = "Exact splits sum (%.2f) must equal total (%.2f)".format(sumExact, total)) }
                            return@launch
                        }
                        SplitCalculator.calculateExactSplits(expenseId, exactMap)
                    }
                    "PERCENTAGE" -> {
                        val pctMap = state.percentages.mapValues { it.value.toDoubleOrNull() ?: 0.0 }
                        val sumPct = pctMap.values.sum()
                        if (Math.abs(sumPct - 100.0) > 0.1) {
                            _uiState.update { it.copy(isLoading = false, error = "Percentages sum (%.1f%%) must equal 100%%".format(sumPct)) }
                            return@launch
                        }
                        SplitCalculator.calculatePercentageSplits(expenseId, total, pctMap)
                    }
                    "SHARES" -> {
                        val sharesMap = state.shares.mapValues { it.value.toDoubleOrNull() ?: 0.0 }
                        SplitCalculator.calculateSharesSplits(expenseId, total, sharesMap)
                    }
                    "ITEMIZED" -> {
                        val tax = state.taxAmount.toDoubleOrNull() ?: 0.0
                        val tip = state.tipAmount.toDoubleOrNull() ?: 0.0
                        SplitCalculator.calculateItemizedSplits(
                            expenseId = expenseId,
                            items = state.items,
                            allMemberIds = allMemberIds,
                            taxAmount = tax,
                            tipAmount = tip,
                            splitMode = state.taxTipSplitMode
                        )
                    }
                    else -> SplitCalculator.calculateEqualSplits(expenseId, total, allMemberIds)
                }

                val itemsToSave = if (state.splitType == "ITEMIZED") {
                    state.items.map { it.copy(expenseId = expenseId) }
                } else emptyList()

                repository.insertExpenseWithDetails(expense, splits, itemsToSave)

                _uiState.update { it.copy(isLoading = false, isSaveSuccess = true) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.localizedMessage ?: "Failed to save expense") }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
