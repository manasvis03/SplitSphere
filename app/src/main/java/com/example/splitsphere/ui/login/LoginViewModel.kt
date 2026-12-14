package com.example.splitsphere.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.splitsphere.data.local.UserSessionManager
import com.example.splitsphere.data.repository.SplitSphereRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val name: String = "",
    val emailOrPhone: String = "",
    val upiId: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val isLoginSuccess: Boolean = false
)

class LoginViewModel(
    private val sessionManager: UserSessionManager,
    private val repository: SplitSphereRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onNameChange(name: String) {
        _uiState.update { it.copy(name = name, error = null) }
    }

    fun onEmailOrPhoneChange(value: String) {
        _uiState.update { it.copy(emailOrPhone = value, error = null) }
    }

    fun onUpiIdChange(upiId: String) {
        _uiState.update { it.copy(upiId = upiId, error = null) }
    }

    fun login() {
        val state = _uiState.value
        if (state.name.isBlank()) {
            _uiState.update { it.copy(error = "Please enter your name") }
            return
        }
        if (state.upiId.isBlank() || !state.upiId.contains("@")) {
            _uiState.update { it.copy(error = "Please enter a valid UPI ID (e.g. name@paytm / name@oksbi)") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                sessionManager.saveUserProfile(
                    name = state.name.trim(),
                    email = if (state.emailOrPhone.contains("@")) state.emailOrPhone.trim() else "",
                    phone = if (!state.emailOrPhone.contains("@")) state.emailOrPhone.trim() else "",
                    upiId = state.upiId.trim()
                )
                _uiState.update { it.copy(isLoading = false, isLoginSuccess = true) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.localizedMessage ?: "Login failed") }
            }
        }
    }

    fun quickDemoLogin() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                repository?.seedDemoData()
                sessionManager.saveUserProfile(
                    name = "Alex Smith",
                    email = "alex.smith@splitsphere.com",
                    phone = "+19876543210",
                    upiId = "alex.smith@oksbi"
                )
                _uiState.update { it.copy(isLoading = false, isLoginSuccess = true) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.localizedMessage ?: "Demo login failed") }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
