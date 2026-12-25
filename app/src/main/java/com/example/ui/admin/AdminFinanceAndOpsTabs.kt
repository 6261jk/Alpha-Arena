package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.PaymentRecord
import com.example.data.SupportTicket
import com.example.data.UserProfile
import com.example.data.WithdrawalRequest
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonCore
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldCore
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.AdminViewModel

@Composable
fun AdminPaymentsTab(
    payments: List<PaymentRecord>,
    isBusy: Boolean,
    adminVm: AdminViewModel
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (payments.isEmpty()) {
            item { Text("No deposit/payment submissions yet.", color = TextSecondary) }
        }
        items(payments, key = { it.id }) { p ->
            val color = when (p.status) {
                "VERIFIED" -> VerifiedEmerald
                "REJECTED" -> CrimsonBright
                else -> WarningAmber
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${p.playerName} • ${formatInr(p.amount)}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("UTR: ${p.utrNumber} • ${p.paymentMethod}", style = MaterialTheme.typography.labelSmall, color = GoldBright)
                            Text("Payer UPI: ${p.upiId}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        StatusPill(p.status, color)
                    }
                    if (p.status == "PENDING_VERIFICATION") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { adminVm.approvePayment(p, "Verified against bank statement") },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald),
                                modifier = Modifier.weight(1f)
                            ) { Text("APPROVE & CREDIT", color = ObsidianCard) }
                            OutlinedButton(
                                onClick = { adminVm.rejectPayment(p.id, "UTR mismatch / not received") },
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, CrimsonBright),
                                modifier = Modifier.weight(1f)
                            ) { Text("REJECT", color = CrimsonBright) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminWithdrawalsTab(
    withdrawals: List<WithdrawalRequest>,
    isBusy: Boolean,
    adminVm: AdminViewModel
) {
    var approving by remember { mutableStateOf<WithdrawalRequest?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (withdrawals.isEmpty()) {
            item { Text("No withdrawal requests yet.", color = TextSecondary) }
        }
        items(withdrawals, key = { it.id }) { w ->
            val color = when (w.status) {
                "APPROVED" -> VerifiedEmerald
                "REJECTED" -> CrimsonBright
                else -> WarningAmber
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${w.playerName} • ${formatInr(w.amount)}", style = MaterialTheme.typography.titleMedium, color = GoldBright)
                            Text("UPI: ${w.upiId} (${w.accountName})", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        StatusPill(w.status, color)
                    }
                    if (w.status == "PENDING") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { approving = w },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald),
                                modifier = Modifier.weight(1f)
                            ) { Text("MARK PAID", color = ObsidianCard) }
                            OutlinedButton(
                                onClick = { adminVm.rejectWithdrawal(w, "Refunded to wallet") },
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, CrimsonBright),
                                modifier = Modifier.weight(1f)
                            ) { Text("REJECT & REFUND", color = CrimsonBright) }
                        }
                    }
                }
            }
        }
    }

    approving?.let { w ->
        var utr by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("Paid via UPI") }
        AlertDialog(
            onDismissRequest = { approving = null },
            containerColor = ObsidianCard,
            title = { Text("APPROVE PAYOUT • ${formatInr(w.amount)}", color = GoldBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Send ${formatInr(w.amount)} to ${w.upiId} (${w.accountName})", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = utr, onValueChange = { utr = it }, label = { Text("Payout UTR Number") }, singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Admin Note") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        adminVm.approveWithdrawal(w, utr, note)
                        approving = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald)
                ) { Text("CONFIRM PAID", color = ObsidianCard) }
            },
            dismissButton = { TextButton(onClick = { approving = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminOpsAndConfigTab(
    users: List<UserProfile>,
    tickets: List<SupportTicket>,
    paymentConfig: AppConfig?,
    isBusy: Boolean,
    adminVm: AdminViewModel
) {
    var upiVpa by remember { mutableStateOf("") }
    var merchantName by remember { mutableStateOf("ALPHA ARENA") }
    var minDep by remember { mutableStateOf("20") }
    var minWdr by remember { mutableStateOf("50") }
    var supportEmail by remember { mutableStateOf("junedkhan62619@gmail.com") }

    LaunchedEffect(paymentConfig?.updatedAt) {
        if (paymentConfig != null) {
            upiVpa = paymentConfig.upiVpa
            merchantName = paymentConfig.merchantName
            minDep = paymentConfig.minDeposit.toInt().toString()
            minWdr = paymentConfig.minWithdrawal.toInt().toString()
            supportEmail = paymentConfig.supportEmail
        }
    }

    var nTitle by remember { mutableStateOf("") }
    var nTitleHi by remember { mutableStateOf("") }
    var nMsg by remember { mutableStateOf("") }
    var nMsgHi by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<SupportTicket?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // UPI Payment Configuration
        item {
            Surface(shape = RoundedCornerShape(14.dp), color = ObsidianCard, border = BorderStroke(1.dp, GoldCore.copy(alpha = 0.5f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("MERCHANT UPI CONFIG", style = MaterialTheme.typography.titleSmall, color = GoldBright)
                    OutlinedTextField(value = upiVpa, onValueChange = { upiVpa = it }, label = { Text("Merchant UPI VPA (e.g. arena@ybl)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = merchantName, onValueChange = { merchantName = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = minDep, onValueChange = { minDep = it.filter(Char::isDigit) }, label = { Text("Min Deposit") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = minWdr, onValueChange = { minWdr = it.filter(Char::isDigit) }, label = { Text("Min Withdraw") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = supportEmail, onValueChange = { supportEmail = it }, label = { Text("Support Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            adminVm.savePaymentConfig(
                                upiVpa, merchantName,
                                minDep.toDoubleOrNull() ?: 20.0,
                                minWdr.toDoubleOrNull() ?: 50.0,
                                supportEmail
                            )
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldCore),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("SAVE PAYMENT CONFIG", color = ObsidianCard) }
                }
            }
        }

        // Broadcast Announcement
        item {
            Surface(shape = RoundedCornerShape(14.dp), color = ObsidianCard, border = BorderStroke(1.dp, ObsidianBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("BROADCAST NOTIFICATION", style = MaterialTheme.typography.titleSmall, color = CrimsonBright)
                    OutlinedTextField(value = nTitle, onValueChange = { nTitle = it }, label = { Text("Title (EN)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nTitleHi, onValueChange = { nTitleHi = it }, label = { Text("Title (HI)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nMsg, onValueChange = { nMsg = it }, label = { Text("Message (EN)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nMsgHi, onValueChange = { nMsgHi = it }, label = { Text("Message (HI)") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            adminVm.broadcast(nTitle, nTitleHi, nMsg, nMsgHi, "ANNOUNCEMENT") {
                                nTitle = ""; nTitleHi = ""; nMsg = ""; nMsgHi = ""
                            }
                        },
                        enabled = !isBusy && nTitle.trim().length >= 2 && nMsg.trim().length >= 2,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonCore),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("SEND ANNOUNCEMENT") }
                }
            }
        }

        // Support Tickets Queue
        item { Text("SUPPORT TICKETS (${tickets.size})", style = MaterialTheme.typography.titleSmall, color = GoldBright) }
        items(tickets, key = { it.id }) { tk ->
            Surface(shape = RoundedCornerShape(12.dp), color = ObsidianCard, border = BorderStroke(1.dp, ObsidianBorder)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${tk.playerName}: ${tk.subject}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(tk.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    OutlinedButton(onClick = { replyTarget = tk }) { Text("Reply") }
                }
            }
        }

        // Player Management
        item { Text("REGISTERED PLAYERS (${users.size})", style = MaterialTheme.typography.titleSmall, color = GoldBright) }
        items(users, key = { it.userId }) { u ->
            Surface(shape = RoundedCornerShape(12.dp), color = ObsidianCard, border = BorderStroke(1.dp, ObsidianBorder)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(u.username, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("UID: ${u.freeFireUid.ifBlank { "Not set" }} • ${u.email}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    OutlinedButton(
                        onClick = { adminVm.setPlayerBanned(u.userId, !u.banned) },
                        border = BorderStroke(1.dp, if (u.banned) VerifiedEmerald else CrimsonBright)
                    ) {
                        Text(if (u.banned) "UNBAN" else "BAN", color = if (u.banned) VerifiedEmerald else CrimsonBright)
                    }
                }
            }
        }
    }

    replyTarget?.let { tk ->
        var reply by remember { mutableStateOf(tk.adminReply) }
        AlertDialog(
            onDismissRequest = { replyTarget = null },
            containerColor = ObsidianCard,
            title = { Text("REPLY TO TICKET", color = GoldBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tk.message, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = reply, onValueChange = { reply = it }, label = { Text("Admin Reply") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(
                    onClick = { adminVm.replyTicket(tk.id, "RESOLVED", reply) { replyTarget = null } },
                    colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald)
                ) { Text("RESOLVE", color = ObsidianCard) }
            },
            dismissButton = { TextButton(onClick = { replyTarget = null }) { Text("Cancel") } }
        )
    }
}
