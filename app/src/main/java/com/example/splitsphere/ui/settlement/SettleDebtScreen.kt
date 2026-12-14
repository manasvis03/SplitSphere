package com.example.splitsphere.ui.settlement

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import com.example.splitsphere.ui.theme.CardGradient1
import com.example.splitsphere.ui.theme.GradientButton
import com.example.splitsphere.ui.theme.HeaderGradient
import com.example.splitsphere.ui.theme.PrimaryGradient
import com.example.splitsphere.ui.theme.VibrantCard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.splitsphere.ui.theme.SplitsphereTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettleDebtScreen(
    viewModel: SettleDebtViewModel,
    onBackClick: () -> Unit,
    onSettlementRecorded: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showPhonePeDialog by remember { mutableStateOf(false) }

    if (showPhonePeDialog) {
        val payeeMember = uiState.members.find { it.id == uiState.selectedPayeeId }
        val payeeUpi = payeeMember?.email?.takeIf { it.contains("@") } ?: "sarah.j@paytm"
        val payeeName = payeeMember?.name ?: "Payee"
        val amountVal = uiState.amount.toDoubleOrNull() ?: 0.0

        PhonePePaymentDialog(
            amount = amountVal,
            recipientName = payeeName,
            recipientUpiId = payeeUpi,
            onPaymentSuccess = {
                showPhonePeDialog = false
                viewModel.recordSettlement()
            },
            onDismiss = { showPhonePeDialog = false }
        )
    }

    LaunchedEffect(uiState.isSettledSuccess) {
        // Handled via PaymentSuccessDialog popup
    }

    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    LaunchedEffect(uiState.infoMessage) {
        uiState.infoMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearInfoMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settle Debt / UPI",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        if (uiState.isSettledSuccess) {
            val payeeMember = uiState.members.find { it.id == uiState.selectedPayeeId }
            val recipientName = payeeMember?.name ?: "Recipient"
            val settledAmount = uiState.amount.toDoubleOrNull() ?: 0.0
            PaymentSuccessDialog(
                amount = settledAmount,
                recipientName = recipientName,
                onDismiss = onSettlementRecorded
            )
        }

        if (uiState.isLoading && uiState.members.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Suggested / Simplified Debts
                if (uiState.simplifiedDebts.isNotEmpty()) {
                    item {
                        Text(
                            text = "Suggested Group Debts",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    items(uiState.simplifiedDebts) { debt ->
                        val debtorName = uiState.members.find { it.id == debt.fromMemberId }?.name ?: "Someone"
                        val payeeName = uiState.members.find { it.id == debt.toMemberId }?.name ?: "Someone"
                        val isSelected = uiState.selectedDebtorId == debt.fromMemberId && uiState.selectedPayeeId == debt.toMemberId
                        val isYouOwe = debt.fromMemberId == uiState.currentUserId
                        val isOwesYou = debt.toMemberId == uiState.currentUserId

                        val relationText = when {
                            isYouOwe -> "You owe $payeeName"
                            isOwesYou -> "$debtorName owes you"
                            else -> "$debtorName owes $payeeName"
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            onClick = { viewModel.selectDebt(debt) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = relationText,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "₹%.2f".format(debt.amount),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (isYouOwe) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Payment & Settlement Actions
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "Settlement Payment Details",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )

                            val payeeMember = uiState.members.find { it.id == uiState.selectedPayeeId }
                            val debtorMember = uiState.members.find { it.id == uiState.selectedDebtorId }
                            val amountVal = uiState.amount.toDoubleOrNull() ?: 0.0

                            val isCurrentUsersDebtToPay = uiState.selectedDebtorId.isNotBlank() && uiState.selectedDebtorId == uiState.currentUserId
                            val isCurrentUsersDebtToReceive = uiState.selectedPayeeId.isNotBlank() && uiState.selectedPayeeId == uiState.currentUserId

                            OutlinedTextField(
                                value = uiState.amount,
                                onValueChange = viewModel::onAmountChange,
                                label = { Text("Amount (₹) *") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )

                            OutlinedTextField(
                                value = uiState.notes,
                                onValueChange = viewModel::onNotesChange,
                                label = { Text("Payment Note") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )

                            // 1. Pay via UPI Button visible ONLY for people that the current logged-in user owes money to (fromUserId == currentUserId)
                            if (isCurrentUsersDebtToPay) {
                                Button(
                                    onClick = {
                                        showPhonePeDialog = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Payment,
                                        contentDescription = null,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                    Text(
                                        text = "Pay via PhonePe / UPI",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }

                            // 2. For debts where the other person owes money to the current user (toUserId == currentUserId),
                            // do not show the payment button; instead, show a "Request / Remind" status or badge.
                            if (isCurrentUsersDebtToReceive) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Notifications,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                            Text(
                                                text = "Payment Request / Reminder",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                        Text(
                                            text = "${debtorMember?.name ?: "This person"} owes you ₹%.2f. You can request or remind them for payment.".format(amountVal),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Button(
                                            onClick = { viewModel.sendPaymentReminder() },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = null,
                                                modifier = Modifier.padding(end = 8.dp)
                                            )
                                            Text("Send Reminder / Request")
                                        }
                                    }
                                }
                            }

                            // Record Settlement Button
                            OutlinedButton(
                                onClick = { viewModel.recordSettlement() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(
                                    text = "Record Settlement in App",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SettleDebtScreenPreview() {
    SplitsphereTheme {
        // Preview placeholder
    }
}
