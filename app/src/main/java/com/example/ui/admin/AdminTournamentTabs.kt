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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Registration
import com.example.data.Tournament
import com.example.data.UiState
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
import com.example.viewmodel.AdminViewModel

@Composable
fun AdminTournamentsTab(
    tournaments: List<Tournament>,
    isBusy: Boolean,
    adminVm: AdminViewModel
) {
    var editing by remember { mutableStateOf<Tournament?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var roomTarget by remember { mutableStateOf<Tournament?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = {
                    editing = null
                    showForm = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonCore),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_create_tournament_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("CREATE NEW TOURNAMENT")
            }
        }
        items(tournaments, key = { it.id }) { t ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                "${t.matchType} • ${t.mode} • ${if (t.entryFee == 0.0) "FREE" else formatInr(t.entryFee)} • Pool ${formatInr(t.prizePool)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Text("Slots: ${t.registeredCount}/${t.totalSlots} • Map: ${t.mapName}", style = MaterialTheme.typography.labelSmall, color = GoldBright)
                        }
                        StatusPill(t.status, GoldCore)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { roomTarget = t }) {
                            Icon(Icons.Default.Key, contentDescription = null, tint = GoldBright)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Room", color = GoldBright)
                        }
                        IconButton(onClick = { editing = t; showForm = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = TextPrimary)
                        }
                        IconButton(onClick = { adminVm.deleteTournament(t.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CrimsonBright)
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("UPCOMING", "LIVE", "COMPLETED", "CANCELLED")) { st ->
                            FilterChip(
                                selected = t.status == st,
                                onClick = { if (!isBusy) adminVm.updateStatus(t.id, st) },
                                label = { Text(st, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        TournamentEditorDialog(
            initial = editing,
            onDismiss = { showForm = false },
            onSave = { title, titleHi, mode, matchType, entryType, fee, pool, perKill, posNote, slots, hoursFromNow, map, rules, rulesHi, status ->
                val sched = editing?.scheduledAtMillis?.takeIf { hoursFromNow <= 0 }
                    ?: (System.currentTimeMillis() + hoursFromNow.coerceAtLeast(1) * 3600_000L)
                adminVm.saveTournament(
                    existingId = editing?.id,
                    existingCreatedAt = editing?.createdAt,
                    existingRegisteredCount = editing?.registeredCount ?: 0L,
                    title = title,
                    titleHi = titleHi,
                    mode = mode,
                    matchType = matchType,
                    entryType = entryType,
                    entryFee = fee,
                    prizePool = pool,
                    perKillPrize = perKill,
                    positionPointsNote = posNote,
                    totalSlots = slots,
                    scheduledAtMillis = sched,
                    mapName = map,
                    rules = rules,
                    rulesHi = rulesHi,
                    status = status,
                    onDone = { showForm = false }
                )
            }
        )
    }

    roomTarget?.let { t ->
        var roomId by remember { mutableStateOf("") }
        var roomPass by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("Join 10 minutes before match start.") }
        var revealed by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { roomTarget = null },
            containerColor = ObsidianCard,
            title = { Text("ROOM CREDENTIALS • ${t.title}", style = MaterialTheme.typography.titleMedium, color = GoldBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = roomId, onValueChange = { roomId = it }, label = { Text("Custom Room ID") }, singleLine = true)
                    OutlinedTextField(value = roomPass, onValueChange = { roomPass = it }, label = { Text("Room Password") }, singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Lobby Instructions") })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = revealed, onCheckedChange = { revealed = it })
                        Text("Reveal immediately to confirmed players", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        adminVm.saveRoom(t.id, roomId, roomPass, note, revealed) { roomTarget = null }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonCore)
                ) { Text("SAVE ROOM") }
            },
            dismissButton = { TextButton(onClick = { roomTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun TournamentEditorDialog(
    initial: Tournament?,
    onDismiss: () -> Unit,
    onSave: (
        title: String, titleHi: String, mode: String, matchType: String, entryType: String,
        fee: Double, pool: Double, perKill: Double, posNote: String, slots: Long,
        hoursFromNow: Long, map: String, rules: String, rulesHi: String, status: String
    ) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var titleHi by remember { mutableStateOf(initial?.titleHi.orEmpty()) }
    var mode by remember { mutableStateOf(initial?.mode ?: "SQUAD") }
    var matchType by remember { mutableStateOf(initial?.matchType ?: "BATTLE_ROYALE") }
    var entryType by remember { mutableStateOf(initial?.entryType ?: "FREE") }
    var fee by remember { mutableStateOf((initial?.entryFee ?: 0.0).toString()) }
    var pool by remember { mutableStateOf((initial?.prizePool ?: 500.0).toString()) }
    var perKill by remember { mutableStateOf((initial?.perKillPrize ?: 10.0).toString()) }
    var posNote by remember { mutableStateOf(initial?.positionPointsNote ?: "Booyah: 12 | #2: 9 | #3: 8 | #4: 7") }
    var slots by remember { mutableStateOf((initial?.totalSlots ?: 48L).toString()) }
    var hoursAhead by remember { mutableStateOf(if (initial == null) "2" else "0") }
    var mapName by remember { mutableStateOf(initial?.mapName ?: "Bermuda") }
    var rules by remember { mutableStateOf(initial?.rules ?: "No hacks. No teaming. Level 30+ required.") }
    var rulesHi by remember { mutableStateOf(initial?.rulesHi ?: "कोई हैक नहीं। कोई टीमिंग नहीं।") }
    var status by remember { mutableStateOf(initial?.status ?: "UPCOMING") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = { Text(if (initial == null) "CREATE TOURNAMENT" else "EDIT TOURNAMENT", color = GoldBright) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title (English)") }, singleLine = true)
                OutlinedTextField(value = titleHi, onValueChange = { titleHi = it }, label = { Text("Title (Hindi)") }, singleLine = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("SOLO", "DUO", "SQUAD")) { m ->
                        FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("BATTLE_ROYALE" to "BR", "CLASH_SQUAD" to "CS").forEach { (k, l) ->
                        FilterChip(selected = matchType == k, onClick = { matchType = k }, label = { Text(l) })
                    }
                    listOf("FREE", "PAID").forEach { e ->
                        FilterChip(selected = entryType == e, onClick = { entryType = e }, label = { Text(e) })
                    }
                }
                if (entryType == "PAID") {
                    OutlinedTextField(
                        value = fee,
                        onValueChange = { fee = it },
                        label = { Text("Entry Fee (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = pool,
                    onValueChange = { pool = it },
                    label = { Text("Prize Pool (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = perKill,
                    onValueChange = { perKill = it },
                    label = { Text("Per Kill Prize (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = slots,
                    onValueChange = { slots = it.filter(Char::isDigit) },
                    label = { Text("Total Slots (2-100)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = hoursAhead,
                    onValueChange = { hoursAhead = it.filter(Char::isDigit) },
                    label = { Text("Starts in X hours (0 keeps current)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(value = mapName, onValueChange = { mapName = it }, label = { Text("Map (Bermuda/Purgatory/Kalahari)") }, singleLine = true)
                OutlinedTextField(value = posNote, onValueChange = { posNote = it }, label = { Text("Position Points Info") })
                OutlinedTextField(value = rules, onValueChange = { rules = it }, label = { Text("Rules (EN)") }, minLines = 2)
                OutlinedTextField(value = rulesHi, onValueChange = { rulesHi = it }, label = { Text("Rules (HI)") }, minLines = 2)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        title, titleHi, mode, matchType, entryType,
                        fee.toDoubleOrNull() ?: 0.0,
                        pool.toDoubleOrNull() ?: 0.0,
                        perKill.toDoubleOrNull() ?: 0.0,
                        posNote,
                        slots.toLongOrNull() ?: 48L,
                        hoursAhead.toLongOrNull() ?: 2L,
                        mapName, rules, rulesHi, status
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonCore)
            ) { Text("SAVE") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AdminResultsTab(
    tournaments: List<Tournament>,
    selectedTournamentId: String?,
    regsState: UiState<List<Registration>>,
    isBusy: Boolean,
    adminVm: AdminViewModel
) {
    val selectedTournament = tournaments.firstOrNull { it.id == selectedTournamentId }
    var targetReg by remember { mutableStateOf<Registration?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("SELECT TOURNAMENT", style = MaterialTheme.typography.titleSmall, color = GoldBright)
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tournaments, key = { it.id }) { t ->
                    FilterChip(
                        selected = t.id == selectedTournamentId,
                        onClick = { adminVm.selectTournamentForResults(t.id) },
                        label = { Text(t.title, maxLines = 1) }
                    )
                }
            }
        }
        val regs = (regsState as? UiState.Success)?.data.orEmpty()
        if (selectedTournament == null) {
            item { Text("Choose a tournament above to publish official kills, position points & prizes.", color = TextSecondary) }
        } else if (regs.isEmpty()) {
            item { Text("No registered players yet for ${selectedTournament.title}.", color = TextSecondary) }
        } else {
            items(regs, key = { it.id }) { reg ->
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
                            Text(reg.playerName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("UID: ${reg.freeFireUid} • Kills: ${reg.kills} • Pos: ${reg.position} • Pts: ${reg.points}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("Prize Credited: ${formatInr(reg.prizeWon)}", style = MaterialTheme.typography.labelSmall, color = VerifiedEmerald)
                        }
                        Button(
                            onClick = { targetReg = reg },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldCore)
                        ) {
                            Text("SCORE", color = ObsidianCard)
                        }
                    }
                }
            }
        }
    }

    if (targetReg != null && selectedTournament != null) {
        val reg = targetReg!!
        var kills by remember { mutableStateOf(reg.kills.toString()) }
        var position by remember { mutableStateOf(if (reg.position > 0) reg.position.toString() else "1") }
        var killPts by remember { mutableStateOf(reg.kills.toString()) }
        var posPts by remember { mutableStateOf("12") }
        var prize by remember { mutableStateOf(reg.prizeWon.toString()) }

        AlertDialog(
            onDismissRequest = { targetReg = null },
            containerColor = ObsidianCard,
            title = { Text("PUBLISH RESULT • ${reg.playerName}", color = GoldBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = kills, onValueChange = { kills = it.filter(Char::isDigit) }, label = { Text("Kills") }, singleLine = true)
                    OutlinedTextField(value = position, onValueChange = { position = it.filter(Char::isDigit) }, label = { Text("Position (1 = Booyah)") }, singleLine = true)
                    OutlinedTextField(value = killPts, onValueChange = { killPts = it.filter(Char::isDigit) }, label = { Text("Kill Points") }, singleLine = true)
                    OutlinedTextField(value = posPts, onValueChange = { posPts = it.filter(Char::isDigit) }, label = { Text("Position Points") }, singleLine = true)
                    OutlinedTextField(value = prize, onValueChange = { prize = it }, label = { Text("Prize Won (₹)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        adminVm.publishResult(
                            selectedTournament,
                            reg,
                            kills.toLongOrNull() ?: 0L,
                            (position.toLongOrNull() ?: 1L).coerceIn(1L, 100L),
                            killPts.toLongOrNull() ?: 0L,
                            posPts.toLongOrNull() ?: 0L,
                            prize.toDoubleOrNull() ?: 0.0
                        ) { targetReg = null }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald)
                ) { Text("PUBLISH & CREDIT", color = ObsidianCard) }
            },
            dismissButton = { TextButton(onClick = { targetReg = null }) { Text("Cancel") } }
        )
    }
}
