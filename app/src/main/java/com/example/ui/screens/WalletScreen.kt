package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.LocalStrings
import com.example.data.UiState
import com.example.data.Wallet
import com.example.data.WalletTransaction
import com.example.data.WithdrawalRequest
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.StatMetricTile
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonCore
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldCore
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun WalletScreen(
    walletState: UiState<Wallet?>,
    transactionsState: UiState<List<WalletTransaction>>,
    withdrawalsState: UiState<List<WithdrawalRequest>>,
    paymentConfigState: UiState<AppConfig?>,
    isBusy: Boolean,
    onAddMoney: () -> Unit,
    onRequestWithdraw: (amount: Double, upiId: String, accountName: String) -> Unit
) {
    val strings = LocalStrings.current
    val wallet = (walletState as? UiState.Success)?.data ?: Wallet()
    val minWithdraw = (paymentConfigState as? UiState.Success)?.data?.minWithdrawal ?: 50.0
    var selectedTab by remember { mutableIntStateOf(0) }
    var showWithdrawDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(strings.navWallet.uppercase(), style = MaterialTheme.typography.headlineLarge, color = TextPrimary)

            // Premium Balance Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, GoldCore.copy(alpha = 0.6f)),
                color = ObsidianCard
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(CrimsonCore.copy(alpha = 0.25f), GoldDeep.copy(alpha = 0.18f), ObsidianCard)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = GoldBright)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.walletBalance, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = formatInr(wallet.balance),
                        style = MaterialTheme.typography.displayMedium,
                        color = GoldBright
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onAddMoney,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonCore),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("wallet_add_money_button")
                        ) {
                            Icon(Icons.Default.AddCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.addMoney, style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = { showWithdrawDialog = true },
                            enabled = !isBusy,
                            border = BorderStroke(1.dp, GoldCore),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("wallet_withdraw_button")
                        ) {
                            Icon(Icons.Default.Payments, contentDescription = null, tint = GoldBright)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.withdrawMoney, color = GoldBright, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatMetricTile(strings.totalDeposited, formatInr(wallet.totalDeposited), TextPrimary, Modifier.weight(1f))
                StatMetricTile(strings.totalWon, formatInr(wallet.totalWon), VerifiedEmerald, Modifier.weight(1f))
                StatMetricTile(strings.totalWithdrawn, formatInr(wallet.totalWithdrawn), GoldCore, Modifier.weight(1f))
            }
        }

        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = ObsidianVoid,
            contentColor = GoldBright
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(strings.transactionHistory, style = MaterialTheme.typography.titleSmall) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(strings.withdrawalRequests, style = MaterialTheme.typography.titleSmall) }
            )
        }

        if (selectedTab == 0) {
            val txs = (transactionsState as? UiState.Success)?.data.orEmpty()
            if (txs.isEmpty()) {
                EmptyArenaState(
                    icon = Icons.Default.AccountBalanceWallet,
                    title = strings.noTransactionsTitle,
                    body = strings.noTransactionsBody,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(txs, key = { it.id }) { tx ->
                        val isCredit = tx.direction == "CREDIT"
                        val color = if (isCredit) VerifiedEmerald else CrimsonBright
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, ObsidianBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isCredit) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                                    contentDescription = tx.direction,
                                    tint = color
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tx.type.replace('_', ' '), style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(tx.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text(formatTimestamp(tx.createdAt?.seconds), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${if (isCredit) "+" else "-"}${formatInr(tx.amount)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = color
                                    )
                                    StatusPill(tx.status, if (tx.status == "COMPLETED") VerifiedEmerald else WarningAmber)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val reqs = (withdrawalsState as? UiState.Success)?.data.orEmpty()
            if (reqs.isEmpty()) {
                EmptyArenaState(
                    icon = Icons.Default.Payments,
                    title = "NO WITHDRAWALS YET",
                    body = "Your withdrawal requests and payout statuses appear here.",
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(reqs, key = { it.id }) { w ->
                        val color = when (w.status) {
                            "APPROVED" -> VerifiedEmerald
                            "REJECTED" -> CrimsonBright
                            else -> WarningAmber
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, ObsidianBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(formatInr(w.amount), style = MaterialTheme.typography.titleMedium, color = GoldBright)
                                    Text("${w.accountName} • ${w.upiId}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    if (w.utrNumber.isNotBlank()) {
                                        Text("Payout UTR: ${w.utrNumber}", style = MaterialTheme.typography.labelSmall, color = VerifiedEmerald)
                                    }
                                    if (w.adminNote.isNotBlank()) {
                                        Text(w.adminNote, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                    }
                                }
                                StatusPill(w.status, color)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWithdrawDialog) {
        var amount by remember { mutableStateOf("") }
        var upiId by remember { mutableStateOf("") }
        var accountName by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showWithdrawDialog = false },
            containerColor = ObsidianCard,
            title = { Text("REQUEST WITHDRAWAL", style = MaterialTheme.typography.titleLarge, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Available: ${formatInr(wallet.balance)} • Min: ${formatInr(minWithdraw)}. Amount is atomically held until admin approval.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text(strings.amountLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text(strings.upiIdLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = accountName,
                        onValueChange = { accountName = it },
                        label = { Text(strings.accountNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) {
                        Text(err!!, color = CrimsonBright, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amount.toDoubleOrNull()
                        when {
                            amt == null || amt < minWithdraw -> err = "Minimum withdrawal is ${formatInr(minWithdraw)}."
                            amt > wallet.balance -> err = "Insufficient verified wallet balance."
                            !upiId.contains("@") -> err = "Enter a valid UPI ID."
                            accountName.trim().length < 2 -> err = "Enter account holder name."
                            else -> {
                                onRequestWithdraw(amt, upiId.trim(), accountName.trim())
                                showWithdrawDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonCore)
                ) {
                    Text("SUBMIT REQUEST")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWithdrawDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
