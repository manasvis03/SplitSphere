package com.example.splitsphere.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.splitsphere.data.local.UserSessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SignUpUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val upiId: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSignUpSuccess: Boolean = false
)

class SignUpViewModel(
    private val sessionManager: UserSessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(SignUpUiState())
    val uiState: StateFlow<SignUpUiState> = _uiState.asStateFlow()

    fun onNameChange(name: String) {
        _uiState.update { it.copy(name = name, error = null) }
    }

    fun onEmailChange(email: String) {
        _uiState.update { it.copy(email = email, error = null) }
    }

    fun onPasswordChange(password: String) {
        _uiState.update { it.copy(password = password, error = null) }
    }

    fun onUpiIdChange(upiId: String) {
        _uiState.update { it.copy(upiId = upiId, error = null) }
    }

    fun signUp() {
        val state = _uiState.value
        if (state.name.isBlank()) {
            _uiState.update { it.copy(error = "Please enter your full name") }
            return
        }
        if (state.email.isBlank() || !state.email.contains("@")) {
            _uiState.update { it.copy(error = "Please enter a valid email address") }
            return
        }
        if (state.password.length < 4) {
            _uiState.update { it.copy(error = "Password/PIN must be at least 4 characters") }
            return
        }
        if (state.upiId.isBlank() || !state.upiId.contains("@")) {
            _uiState.update { it.copy(error = "Please enter a valid UPI ID (e.g. name@paytm)") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                sessionManager.saveUserProfile(
                    name = state.name.trim(),
                    email = state.email.trim(),
                    phone = "",
                    upiId = state.upiId.trim(),
                    password = state.password
                )
                _uiState.update { it.copy(isLoading = false, isSignUpSuccess = true) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.localizedMessage ?: "Sign up failed") }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
