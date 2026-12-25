package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.EntryType
import com.example.data.LocalStrings
import com.example.data.Registration
import com.example.data.Tournament
import com.example.data.UiState
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LoadingArenaBox
import com.example.ui.components.TournamentCard
import com.example.ui.theme.CrimsonCore
import com.example.ui.theme.GoldBright
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun TournamentsListScreen(
    entryType: EntryType,
    tournamentsState: UiState<List<Tournament>>,
    registrationsState: UiState<List<Registration>>,
    isAdmin: Boolean,
    onOpenTournament: (String) -> Unit,
    onOpenAdmin: () -> Unit
) {
    val strings = LocalStrings.current
    var modeFilter by remember { mutableStateOf("ALL") }
    var typeFilter by remember { mutableStateOf("ALL") }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val joinedIds = remember(registrationsState) {
        (registrationsState as? UiState.Success)?.data?.map { it.tournamentId }?.toSet().orEmpty()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = if (entryType == EntryType.FREE) strings.freeTournaments else strings.paidTournaments,
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary
            )
            Text(
                text = if (entryType == EntryType.FREE) {
                    "Zero entry fee • Instant verified slot booking"
                } else {
                    "Verified wallet entry • Transparent prize pools"
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf("ALL", "SOLO", "DUO", "SQUAD")) { mode ->
                FilterChip(
                    selected = modeFilter == mode,
                    onClick = { modeFilter = mode },
                    label = { Text(mode, style = MaterialTheme.typography.labelLarge) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = ObsidianCard,
                        selectedContainerColor = CrimsonCore,
                        labelColor = TextSecondary,
                        selectedLabelColor = TextPrimary
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL" to "ALL MODES", "BATTLE_ROYALE" to "BATTLE ROYALE", "CLASH_SQUAD" to "CLASH SQUAD")
                .forEach { (key, label) ->
                    FilterChip(
                        selected = typeFilter == key,
                        onClick = { typeFilter = key },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ObsidianCard,
                            selectedContainerColor = GoldBright.copy(alpha = 0.22f),
                            labelColor = TextSecondary,
                            selectedLabelColor = GoldBright
                        )
                    )
                }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when (tournamentsState) {
            is UiState.Loading -> LoadingArenaBox()
            is UiState.Error -> ErrorBanner(
                message = tournamentsState.message,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            is UiState.Success -> {
                val filtered = tournamentsState.data.filter { t ->
                    val entryMatch = if (entryType == EntryType.FREE) t.entryFee == 0.0 else t.entryFee > 0.0
                    val modeMatch = modeFilter == "ALL" || t.mode == modeFilter
                    val typeMatch = typeFilter == "ALL" || t.matchType == typeFilter
                    entryMatch && modeMatch && typeMatch
                }
                if (filtered.isEmpty()) {
                    EmptyArenaState(
                        icon = Icons.Default.SportsEsports,
                        title = strings.noTournamentsTitle,
                        body = strings.noTournamentsBody,
                        actionLabel = if (isAdmin) strings.openAdminCta else null,
                        onAction = if (isAdmin) onOpenAdmin else null,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(filtered, key = { it.id }) { t ->
                            TournamentCard(
                                tournament = t,
                                isJoined = joinedIds.contains(t.id),
                                nowMillis = nowMillis,
                                onClick = { onOpenTournament(t.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}
