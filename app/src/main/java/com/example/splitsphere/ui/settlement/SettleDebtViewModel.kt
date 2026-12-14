package com.example.splitsphere.ui.settlement

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.splitsphere.data.local.entity.Member
import com.example.splitsphere.data.local.entity.Settlement
import com.example.splitsphere.data.repository.SplitSphereRepository
import com.example.splitsphere.domain.model.SimplifiedDebt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class SettleDebtUiState(
    val groupId: String = "",
    val members: List<Member> = emptyList(),
    val simplifiedDebts: List<SimplifiedDebt> = emptyList(),
    val selectedDebtorId: String = "",
    val selectedPayeeId: String = "",
    val amount: String = "",
    val notes: String = "SplitSphere Settlement",
    val isLoading: Boolean = false,
    val error: String? = null,
    val infoMessage: String? = null,
    val isSettledSuccess: Boolean = false,
    val currentUserId: String = ""
)

class SettleDebtViewModel(
    private val repository: SplitSphereRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettleDebtUiState())
    val uiState: StateFlow<SettleDebtUiState> = _uiState.asStateFlow()

    fun loadGroupData(groupId: String, initialDebtorId: String?, initialPayeeId: String?, initialAmount: Double?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, groupId = groupId) }
            try {
                val members = repository.getMembersForGroup(groupId)
                val debts = repository.getSimplifiedDebtsForGroup(groupId)
                val currentUserId = members.find { it.isCurrentUser }?.id ?: members.firstOrNull()?.id ?: ""

                val defaultDebt = debts.find { it.fromMemberId == currentUserId }
                    ?: debts.find { it.toMemberId == currentUserId }
                    ?: debts.firstOrNull()

                val debtorId = initialDebtorId ?: defaultDebt?.fromMemberId ?: members.firstOrNull()?.id ?: ""
                val payeeId = initialPayeeId ?: defaultDebt?.toMemberId ?: members.getOrNull(1)?.id ?: ""
                val amt = initialAmount ?: defaultDebt?.amount ?: 0.0

                _uiState.update {
                    it.copy(
                        members = members,
                        simplifiedDebts = debts,
                        currentUserId = currentUserId,
                        selectedDebtorId = debtorId,
                        selectedPayeeId = payeeId,
                        amount = if (amt > 0.0) "%.2f".format(amt) else "",
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.localizedMessage) }
            }
        }
    }

    fun selectDebt(debt: SimplifiedDebt) {
        _uiState.update {
            it.copy(
                selectedDebtorId = debt.fromMemberId,
                selectedPayeeId = debt.toMemberId,
                amount = "%.2f".format(debt.amount)
            )
        }
    }

    fun onDebtorChange(memberId: String) {
        _uiState.update { it.copy(selectedDebtorId = memberId) }
    }

    fun onPayeeChange(memberId: String) {
        _uiState.update { it.copy(selectedPayeeId = memberId) }
    }

    fun onAmountChange(amount: String) {
        _uiState.update { it.copy(amount = amount) }
    }

    fun onNotesChange(notes: String) {
        _uiState.update { it.copy(notes = notes) }
    }

    fun recordSettlement() {
        val state = _uiState.value
        val amt = state.amount.toDoubleOrNull() ?: 0.0

        if (state.selectedDebtorId.isBlank() || state.selectedPayeeId.isBlank()) {
            _uiState.update { it.copy(error = "Please select payer and payee") }
            return
        }
        if (state.selectedDebtorId == state.selectedPayeeId) {
            _uiState.update { it.copy(error = "Payer and payee cannot be the same person") }
            return
        }
        if (amt <= 0.0) {
            _uiState.update { it.copy(error = "Settlement amount must be greater than 0") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val settlement = Settlement(
                    id = UUID.randomUUID().toString(),
                    groupId = state.groupId,
                    payerId = state.selectedDebtorId,
                    payeeId = state.selectedPayeeId,
                    amount = amt,
                    notes = state.notes.trim()
                )
                repository.insertSettlement(settlement)
                _uiState.update { it.copy(isLoading = false, isSettledSuccess = true) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.localizedMessage ?: "Failed to record settlement") }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun sendPaymentReminder() {
        val state = _uiState.value
        val debtorMember = state.members.find { it.id == state.selectedDebtorId }
        val debtorName = debtorMember?.name ?: "Member"
        _uiState.update { it.copy(infoMessage = "Payment reminder sent to $debtorName!") }
    }

    fun clearInfoMessage() {
        _uiState.update { it.copy(infoMessage = null) }
    }
}
