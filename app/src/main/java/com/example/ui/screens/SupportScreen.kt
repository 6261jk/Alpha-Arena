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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.LocalStrings
import com.example.data.SupportTicket
import com.example.data.UiState
import com.example.ui.components.ArenaBackHeader
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonCore
import com.example.ui.theme.GoldBright
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun SupportScreen(
    ticketsState: UiState<List<SupportTicket>>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmitTicket: (category: String, subject: String, message: String) -> Unit
) {
    val strings = LocalStrings.current
    val categories = listOf("PAYMENT", "MATCH_ISSUE", "WITHDRAWAL", "ACCOUNT", "REPORT_HACKER")
    var selectedCategory by remember { mutableStateOf("PAYMENT") }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        ArenaBackHeader(title = strings.supportTitle, onBack = onBack)

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("RAISE A TICKET", style = MaterialTheme.typography.titleSmall, color = GoldBright)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(categories) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat.replace('_', ' '), style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CrimsonCore,
                                        selectedLabelColor = TextPrimary
                                    )
                                )
                            }
                        }
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text("Subject") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = message,
                            onValueChange = { message = it },
                            label = { Text("Describe your issue in detail") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (err != null) {
                            Text(err!!, color = CrimsonBright, style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = {
                                if (subject.trim().length < 3 || message.trim().length < 5) {
                                    err = "Please enter a clear subject and description."
                                } else {
                                    err = null
                                    onSubmitTicket(selectedCategory, subject.trim(), message.trim())
                                    subject = ""
                                    message = ""
                                }
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonCore),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("submit_ticket_button")
                        ) {
                            Text(strings.submitTicket, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            item {
                Text("MY TICKETS", style = MaterialTheme.typography.titleSmall, color = GoldBright)
            }
            val list = (ticketsState as? UiState.Success)?.data.orEmpty()
            if (list.isEmpty()) {
                item {
                    EmptyArenaState(
                        icon = Icons.Default.SupportAgent,
                        title = strings.noTicketsTitle,
                        body = strings.noTicketsBody
                    )
                }
            } else {
                items(list, key = { it.id }) { tk ->
                    val statusColor = when (tk.status) {
                        "RESOLVED" -> VerifiedEmerald
                        "IN_PROGRESS" -> GoldBright
                        else -> WarningAmber
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, ObsidianBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tk.subject, style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f))
                                StatusPill(tk.status, statusColor)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(tk.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            if (tk.adminReply.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = VerifiedEmerald.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, VerifiedEmerald.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = "Admin Reply: ${tk.adminReply}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VerifiedEmerald,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(formatTimestamp(tk.createdAt?.seconds), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                }
            }
        }
    }
}
