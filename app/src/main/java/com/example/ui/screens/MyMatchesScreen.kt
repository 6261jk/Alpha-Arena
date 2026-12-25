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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.LocalStrings
import com.example.data.MatchRoom
import com.example.data.Registration
import com.example.data.UiState
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LoadingArenaBox
import com.example.ui.components.RoomCredentialCard
import com.example.ui.components.StatMetricTile
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.GoldBright
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun MyMatchesScreen(
    registrationsState: UiState<List<Registration>>,
    roomCache: Map<String, MatchRoom?>,
    onLoadRoom: (String) -> Unit,
    onOpenTournament: (String) -> Unit
) {
    val strings = LocalStrings.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        Text(
            text = strings.myMatchesTitle,
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary,
            modifier = Modifier.padding(16.dp)
        )

        when (registrationsState) {
            is UiState.Loading -> LoadingArenaBox()
            is UiState.Error -> ErrorBanner(registrationsState.message, Modifier.padding(horizontal = 16.dp))
            is UiState.Success -> {
                val regs = registrationsState.data
                LaunchedEffect(regs) {
                    regs.filter { it.status == "CONFIRMED" }.forEach { onLoadRoom(it.tournamentId) }
                }
                if (regs.isEmpty()) {
                    EmptyArenaState(
                        icon = Icons.Default.ConfirmationNumber,
                        title = strings.noMatchesTitle,
                        body = strings.noMatchesBody,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(regs, key = { it.id }) { reg ->
                            val statusColor = when (reg.status) {
                                "CONFIRMED" -> VerifiedEmerald
                                "PENDING_VERIFICATION" -> WarningAmber
                                else -> CrimsonBright
                            }
                            Surface(
                                onClick = { onOpenTournament(reg.tournamentId) },
                                shape = RoundedCornerShape(16.dp),
                                color = ObsidianCard,
                                border = BorderStroke(1.dp, ObsidianBorder)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(reg.tournamentTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                            Text(
                                                "UID: ${reg.freeFireUid} • ${reg.paymentMethod}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                        StatusPill(reg.status, statusColor)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StatMetricTile("KILLS", reg.kills.toString(), CrimsonBright, Modifier.weight(1f))
                                        StatMetricTile("POS", if (reg.position > 0) "#${reg.position}" else "-", GoldBright, Modifier.weight(1f))
                                        StatMetricTile("PTS", reg.points.toString(), TextPrimary, Modifier.weight(1f))
                                        StatMetricTile("PRIZE", formatInr(reg.prizeWon), VerifiedEmerald, Modifier.weight(1f))
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    RoomCredentialCard(
                                        isJoinedConfirmed = reg.status == "CONFIRMED",
                                        room = roomCache[reg.tournamentId]
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
