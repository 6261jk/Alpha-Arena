package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.LocalStrings
import com.example.data.PaymentRecord
import com.example.data.UiState
import com.example.ui.components.ArenaBackHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonCore
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldCore
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun PaymentScreen(
    paymentConfigState: UiState<AppConfig?>,
    paymentsState: UiState<List<PaymentRecord>>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmitDeposit: (amount: Double, utr: String, upiId: String, method: String) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val config = (paymentConfigState as? UiState.Success)?.data
    val merchantVpa = config?.upiVpa.orEmpty().trim()
    val merchantName = config?.merchantName?.ifBlank { "ALPHA ARENA" } ?: "ALPHA ARENA"
    val minDeposit = config?.minDeposit ?: 20.0

    var amountText by remember { mutableStateOf("") }
    var utrText by remember { mutableStateOf("") }
    var payerUpi by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("UPI") }
    var validationError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        ArenaBackHeader(title = strings.paymentTitle, onBack = onBack)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Honesty / Security Notice
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GoldCore.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, GoldCore.copy(alpha = 0.55f))
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = GoldBright)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.paymentHonestyBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Merchant UPI Card
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.QrCode2, contentDescription = null, tint = CrimsonBright)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("MERCHANT UPI / QR", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        }
                        if (merchantVpa.isBlank()) {
                            Text(
                                text = strings.upiNotConfigured,
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarningAmber
                            )
                        } else {
                            Text(merchantName, style = MaterialTheme.typography.titleMedium, color = GoldBright)
                            Text("UPI ID: $merchantVpa", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            Text("Min Deposit: ${formatInr(minDeposit)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = {
                                    val amt = amountText.toDoubleOrNull()
                                    val uri = Uri.Builder()
                                        .scheme("upi")
                                        .authority("pay")
                                        .appendQueryParameter("pa", merchantVpa)
                                        .appendQueryParameter("pn", merchantName)
                                        .appendQueryParameter("cu", "INR")
                                        .apply {
                                            if (amt != null && amt > 0) appendQueryParameter("am", "%.2f".format(amt))
                                        }
                                        .build()
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "No UPI app installed on this device.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                border = BorderStroke(1.dp, GoldCore),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("launch_upi_app_button")
                            ) {
                                Icon(Icons.Default.OpenInNew, contentDescription = null, tint = GoldBright)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.openUpiApp, color = GoldBright)
                            }
                        }
                    }
                }
            }

            // Submission Form
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("SUBMIT PAYMENT PROOF", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("UPI", "QR", "GATEWAY").forEach { m ->
                                FilterChip(
                                    selected = method == m,
                                    onClick = { method = m },
                                    label = { Text(m) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CrimsonCore,
                                        selectedLabelColor = TextPrimary
                                    )
                                )
                            }
                        }
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it },
                            label = { Text(strings.amountLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("deposit_amount_input")
                        )
                        OutlinedTextField(
                            value = utrText,
                            onValueChange = { utrText = it },
                            label = { Text(strings.utrHint) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("deposit_utr_input")
                        )
                        OutlinedTextField(
                            value = payerUpi,
                            onValueChange = { payerUpi = it },
                            label = { Text("${strings.upiIdLabel} (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (validationError != null) {
                            Text(validationError!!, color = CrimsonBright, style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = {
                                val amt = amountText.toDoubleOrNull()
                                when {
                                    amt == null || amt < minDeposit ->
                                        validationError = "Minimum deposit is ${formatInr(minDeposit)}."
                                    utrText.trim().length < 6 ->
                                        validationError = "Enter a valid UTR / Transaction Reference (at least 6 characters)."
                                    else -> {
                                        validationError = null
                                        onSubmitDeposit(amt, utrText.trim(), payerUpi.trim().ifBlank { merchantVpa }, method)
                                        amountText = ""
                                        utrText = ""
                                    }
                                }
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonCore),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("submit_deposit_button")
                        ) {
                            Text(strings.submitUtr, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Recent Submissions
            item {
                Text("YOUR PAYMENT REQUESTS", style = MaterialTheme.typography.titleSmall, color = GoldCore)
            }
            val list = (paymentsState as? UiState.Success)?.data.orEmpty()
            if (list.isEmpty()) {
                item {
                    Text(
                        "No deposits submitted yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            } else {
                items(list, key = { it.id }) { pay ->
                    val statusColor = when (pay.status) {
                        "VERIFIED" -> VerifiedEmerald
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
                                Text(formatInr(pay.amount), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("UTR: ${pay.utrNumber} • ${pay.paymentMethod}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(formatTimestamp(pay.createdAt?.seconds), style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                if (pay.adminNote.isNotBlank()) {
                                    Text("Note: ${pay.adminNote}", style = MaterialTheme.typography.bodySmall, color = statusColor)
                                }
                            }
                            StatusPill(pay.status, statusColor)
                        }
                    }
                }
            }
        }
    }
}
