package com.example.splitsphere.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "user_session")

data class UserProfile(
    val name: String,
    val email: String,
    val phone: String,
    val upiId: String
)

class UserSessionManager(private val context: Context) {
    companion object {
        private val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        private val USER_NAME = stringPreferencesKey("user_name")
        private val USER_EMAIL = stringPreferencesKey("user_email")
        private val USER_PHONE = stringPreferencesKey("user_phone")
        private val USER_UPI_ID = stringPreferencesKey("user_upi_id")
        private val USER_PASSWORD = stringPreferencesKey("user_password")
    }

    val isLoggedInFlow: Flow<Boolean> = context.dataStore.data
        .map { preferences -> preferences[IS_LOGGED_IN] ?: false }

    val userProfileFlow: Flow<UserProfile> = context.dataStore.data
        .map { preferences ->
            UserProfile(
                name = preferences[USER_NAME] ?: "",
                email = preferences[USER_EMAIL] ?: "",
                phone = preferences[USER_PHONE] ?: "",
                upiId = preferences[USER_UPI_ID] ?: ""
            )
        }

    suspend fun saveUserProfile(name: String, email: String, phone: String, upiId: String, password: String = "") {
        context.dataStore.edit { preferences ->
            preferences[IS_LOGGED_IN] = true
            preferences[USER_NAME] = name
            preferences[USER_EMAIL] = email
            preferences[USER_PHONE] = phone
            preferences[USER_UPI_ID] = upiId
            if (password.isNotBlank()) {
                preferences[USER_PASSWORD] = password
            }
        }
    }

    suspend fun logout() {
        context.dataStore.edit { preferences ->
            preferences[IS_LOGGED_IN] = false
            preferences[USER_NAME] = ""
            preferences[USER_EMAIL] = ""
            preferences[USER_PHONE] = ""
            preferences[USER_UPI_ID] = ""
            preferences[USER_PASSWORD] = ""
        }
    }
}
