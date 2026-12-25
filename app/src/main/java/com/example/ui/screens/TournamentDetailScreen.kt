package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LocalStrings
import com.example.data.MatchRoom
import com.example.data.MatchType
import com.example.data.Registration
import com.example.data.Tournament
import com.example.data.TournamentStatus
import com.example.data.UserProfile
import com.example.data.Wallet
import com.example.ui.components.AlphaImage
import com.example.ui.components.ArenaBackHeader
import com.example.ui.components.RoomCredentialCard
import com.example.ui.components.StatMetricTile
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCountdown
import com.example.ui.components.formatInr
import com.example.ui.components.formatMatchDateTime
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonCore
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldCore
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald
import kotlinx.coroutines.delay

@Composable
fun TournamentDetailScreen(
    tournament: Tournament?,
    registration: Registration?,
    room: MatchRoom?,
    profile: UserProfile?,
    wallet: Wallet?,
    isBusy: Boolean,
    onLoadRoom: () -> Unit,
    onBack: () -> Unit,
    onJoinFree: (String) -> Unit,
    onJoinPaidWithWallet: (String) -> Unit,
    onGoToPayment: () -> Unit,
    onGoToProfile: () -> Unit
) {
    val strings = LocalStrings.current
    var showJoinDialog by remember { mutableStateOf(false) }
    var squadName by remember { mutableStateOf("") }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val walletBalance = wallet?.balance ?: 0.0

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    LaunchedEffect(tournament?.id, registration?.status) {
        if (tournament != null && registration?.status == "CONFIRMED") {
            onLoadRoom()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        ArenaBackHeader(
            title = tournament?.localizedTitle(strings.langCode) ?: "TOURNAMENT",
            onBack = onBack
        )

        if (tournament == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Tournament not found.", color = TextSecondary)
            }
            return@Column
        }

        val bannerRes = if (tournament.matchTypeEnum == MatchType.CLASH_SQUAD) {
            R.drawable.img_tournament_cs
        } else {
            R.drawable.img_tournament_br
        }
        val isJoinedConfirmed = registration?.status == "CONFIRMED"
        val fillRatio = if (tournament.totalSlots > 0) {
            (tournament.registeredCount.toFloat() / tournament.totalSlots.toFloat()).coerceIn(0f, 1f)
        } else 0f

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    color = ObsidianCard
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 8.5f)
                    ) {
                        AlphaImage(
                            drawableRes = bannerRes,
                            contentDescription = tournament.title,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, ObsidianVoid.copy(alpha = 0.92f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(tournament.statusEnum.name, GoldBright)
                                StatusPill("${tournament.matchTypeEnum.label} • ${tournament.modeEnum.label}", CrimsonBright)
                                StatusPill(tournament.mapName, TextPrimary)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = tournament.localizedTitle(strings.langCode),
                                style = MaterialTheme.typography.headlineLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = formatMatchDateTime(tournament.scheduledAtMillis),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Countdown strip
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, GoldCore.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Timer, contentDescription = null, tint = GoldCore)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("MATCH STARTS IN", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        }
                        Text(
                            text = formatCountdown(tournament.scheduledAtMillis, nowMillis),
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldBright
                        )
                    }
                }
            }

            // Metrics Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMetricTile(
                        strings.entryFee,
                        if (tournament.entryFee == 0.0) strings.freeBadge else formatInr(tournament.entryFee),
                        if (tournament.entryFee == 0.0) VerifiedEmerald else GoldBright,
                        Modifier.weight(1f)
                    )
                    StatMetricTile(strings.prizePool, formatInr(tournament.prizePool), GoldCore, Modifier.weight(1f))
                    StatMetricTile(strings.perKill, formatInr(tournament.perKillPrize), CrimsonBright, Modifier.weight(1f))
                }
            }

            // Slots progress
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${strings.slots}: ${tournament.registeredCount}/${tournament.totalSlots}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("${tournament.availableSlots} AVAILABLE", style = MaterialTheme.typography.labelMedium, color = VerifiedEmerald)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { fillRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = CrimsonBright,
                            trackColor = ObsidianCardElevated
                        )
                    }
                }
            }

            // Room ID & Password
            item {
                RoomCredentialCard(
                    isJoinedConfirmed = isJoinedConfirmed,
                    room = room
                )
            }

            // Scoring & Rules
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("POINTS SYSTEM", style = MaterialTheme.typography.titleSmall, color = GoldCore)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = tournament.positionPointsNote.ifBlank { "Kill Points + Official Position Points" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(strings.rulesTitle, style = MaterialTheme.typography.titleSmall, color = CrimsonBright)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = tournament.localizedRules(strings.langCode).ifBlank {
                                "• No hacks, scripts, or emulators.\n• Join the room 10 minutes before start.\n• Duplicate accounts will be disqualified."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Winner Banner if completed
            if (tournament.winnerName.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GoldCore.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, GoldBright)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = GoldBright)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("OFFICIAL CHAMPION", style = MaterialTheme.typography.labelSmall, color = GoldBright)
                                Text(tournament.winnerName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Bottom Sticky CTA
        Surface(
            color = ObsidianCard,
            border = BorderStroke(1.dp, ObsidianBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isJoinedConfirmed) {
                    Button(
                        onClick = onLoadRoom,
                        colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("refresh_room_button")
                    ) {
                        Text("SLOT CONFIRMED • REFRESH ROOM", color = ObsidianVoid, style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    val canRegister = tournament.statusEnum == TournamentStatus.UPCOMING && tournament.availableSlots > 0
                    val needsFunds = tournament.entryFee > 0.0 && walletBalance < tournament.entryFee
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (tournament.entryFee == 0.0) strings.freeBadge else formatInr(tournament.entryFee),
                            style = MaterialTheme.typography.titleLarge,
                            color = if (tournament.entryFee == 0.0) VerifiedEmerald else GoldBright
                        )
                        if (tournament.entryFee > 0.0) {
                            Text(
                                text = "Wallet: ${formatInr(walletBalance)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (needsFunds) CrimsonBright else TextSecondary
                            )
                        }
                    }
                    if (needsFunds && canRegister) {
                        OutlinedButton(
                            onClick = onGoToPayment,
                            border = BorderStroke(1.dp, GoldCore),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("add_money_for_join_button")
                        ) {
                            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = GoldBright)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.addMoney, color = GoldBright)
                        }
                    } else {
                        Button(
                            onClick = { showJoinDialog = true },
                            enabled = canRegister && !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonCore),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("join_tournament_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(color = GoldBright, strokeWidth = 2.dp)
                            } else {
                                Text(
                                    text = if (canRegister) strings.joinNow else strings.full,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showJoinDialog && tournament != null) {
        val missingUid = profile?.freeFireUid.isNullOrBlank()
        AlertDialog(
            onDismissRequest = { showJoinDialog = false },
            containerColor = ObsidianCard,
            title = {
                Text("CONFIRM REGISTRATION", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (missingUid) {
                        Text(
                            text = "You must add your Free Fire UID in Profile before joining tournaments.",
                            color = CrimsonBright,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        Text(
                            text = "Player: ${profile?.username} (UID: ${profile?.freeFireUid})",
                            color = GoldBright,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (tournament.entryFee > 0.0) {
                            Text(
                                text = "Entry fee ${formatInr(tournament.entryFee)} will be atomically deducted from your verified wallet balance (${formatInr(walletBalance)}).",
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            Text(
                                text = "Free entry • Your slot will be booked automatically without duplicate entries.",
                                color = VerifiedEmerald,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (tournament.mode != "SOLO") {
                            OutlinedTextField(
                                value = squadName,
                                onValueChange = { squadName = it },
                                label = { Text("Team / Squad Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (missingUid) {
                    Button(
                        onClick = {
                            showJoinDialog = false
                            onGoToProfile()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldCore)
                    ) {
                        Text("UPDATE PROFILE", color = ObsidianVoid)
                    }
                } else {
                    Button(
                        onClick = {
                            showJoinDialog = false
                            if (tournament.entryFee == 0.0) {
                                onJoinFree(squadName)
                            } else {
                                onJoinPaidWithWallet(squadName)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonCore),
                        modifier = Modifier.testTag("confirm_join_dialog_button")
                    ) {
                        Text(if (tournament.entryFee == 0.0) "BOOK FREE SLOT" else "PAY & JOIN")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showJoinDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
