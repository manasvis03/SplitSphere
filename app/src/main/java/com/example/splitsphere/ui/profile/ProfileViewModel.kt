package com.example.splitsphere.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.splitsphere.data.local.UserSessionManager
import com.example.splitsphere.data.local.UserProfile
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val userProfile: UserProfile = UserProfile("", "", "", ""),
    val currency: String = "₹ (INR)",
    val notificationsEnabled: Boolean = true,
    val darkModeEnabled: Boolean = false,
    val isLoading: Boolean = false
)

class ProfileViewModel(
    private val userSessionManager: UserSessionManager
) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> = userSessionManager.userProfileFlow
        .map { profile ->
            ProfileUiState(userProfile = profile, isLoading = false)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ProfileUiState(isLoading = true)
        )

    fun updateCurrency(currency: String) {
        // Can be saved or kept in state
    }

    fun toggleNotifications(enabled: Boolean) {
        // State update
    }

    fun toggleDarkMode(enabled: Boolean) {
        // State update
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            userSessionManager.logout()
            onLoggedOut()
        }
    }
}
