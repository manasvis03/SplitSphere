package com.example.splitsphere.ui.group

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class InviteFriendsUiState(
    val inviteCode: String = "SPLIT-${UUID.randomUUID().toString().take(6).uppercase()}",
    val inviteMessage: String = "",
    val friendEmail: String = ""
)

class InviteFriendsViewModel : ViewModel() {
    private val code = "SPLIT-" + UUID.randomUUID().toString().take(6).uppercase()
    private val inviteLink = "https://splitsphere.app/join?code=$code"
    private val message = "Hey! Join me on SplitSphere to easily split bills, track shared expenses, and settle up. Use my invite code: $code\nJoin link: $inviteLink\n\nDownload SplitSphere now!"

    private val _uiState = MutableStateFlow(
        InviteFriendsUiState(
            inviteCode = code,
            inviteMessage = message,
            friendEmail = ""
        )
    )
    val uiState: StateFlow<InviteFriendsUiState> = _uiState.asStateFlow()

    fun updateFriendEmail(email: String) {
        _uiState.value = _uiState.value.copy(friendEmail = email)
    }

    fun shareInvite(context: Context) {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, _uiState.value.inviteMessage)
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, "Invite Friends via")
        shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(shareIntent)
    }

    fun sendEmailInvite(context: Context) {
        val email = _uiState.value.friendEmail.trim()
        if (email.isEmpty()) {
            Toast.makeText(context, "Please enter your friend's email address", Toast.LENGTH_SHORT).show()
            return
        }
        val subject = "Join my SplitSphere expense group"
        val body = _uiState.value.inviteMessage

        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$email")
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "No email application found", Toast.LENGTH_SHORT).show()
        }
    }
}
