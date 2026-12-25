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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LeaderboardEntry
import com.example.data.LocalStrings
import com.example.data.MatchResult
import com.example.data.UiState
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LoadingArenaBox
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.BronzeRank
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldCore
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverRank
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald

@Composable
fun LeaderboardScreen(
    leaderboardState: UiState<List<LeaderboardEntry>>,
    resultsState: UiState<List<MatchResult>>
) {
    val strings = LocalStrings.current
    var tab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        Text(
            text = strings.leaderboardTitle,
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary,
            modifier = Modifier.padding(16.dp)
        )
        PrimaryTabRow(
            selectedTabIndex = tab,
            containerColor = ObsidianVoid,
            contentColor = GoldBright
        ) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("RANKINGS") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(strings.resultsHistory) })
        }

        if (tab == 0) {
            when (leaderboardState) {
                is UiState.Loading -> LoadingArenaBox()
                is UiState.Error -> ErrorBanner(leaderboardState.message, Modifier.padding(16.dp))
                is UiState.Success -> {
                    val entries = leaderboardState.data
                    if (entries.isEmpty()) {
                        EmptyArenaState(
                            icon = Icons.Default.EmojiEvents,
                            title = strings.noLeaderboardTitle,
                            body = strings.noLeaderboardBody,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(entries, key = { _, e -> e.userId }) { idx, e ->
                                val rank = idx + 1
                                val rankColor = when (rank) {
                                    1 -> GoldBright
                                    2 -> SilverRank
                                    3 -> BronzeRank
                                    else -> TextSecondary
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ObsidianCard,
                                    border = BorderStroke(
                                        1.dp,
                                        if (rank <= 3) rankColor.copy(alpha = 0.7f) else ObsidianBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "#$rank",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = rankColor,
                                            modifier = Modifier.width(40.dp)
                                        )
                                        PlayerAvatarBadge(e.avatarId, size = 42.dp)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = e.playerName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${e.totalWins} Booyah • ${e.totalKills} kills • ${e.matchesPlayed} matches",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("${e.totalPoints} PTS", style = MaterialTheme.typography.titleSmall, color = GoldCore)
                                            Text(formatInr(e.totalEarnings), style = MaterialTheme.typography.labelSmall, color = VerifiedEmerald)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            when (resultsState) {
                is UiState.Loading -> LoadingArenaBox()
                is UiState.Error -> ErrorBanner(resultsState.message, Modifier.padding(16.dp))
                is UiState.Success -> {
                    val results = resultsState.data
                    if (results.isEmpty()) {
                        EmptyArenaState(
                            icon = Icons.Default.EmojiEvents,
                            title = "NO MATCH RESULTS YET",
                            body = "Published tournament results will appear here.",
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(results, key = { it.id }) { res ->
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
                                            Text(res.tournamentTitle, style = MaterialTheme.typography.titleSmall, color = GoldBright)
                                            Text(
                                                "${res.playerName} • UID ${res.freeFireUid}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextPrimary
                                            )
                                            Text(
                                                "Kills: ${res.kills} (${res.killPoints} pts) • Pos: #${res.position} (${res.positionPoints} pts)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            StatusPill("${res.totalPoints} PTS", CrimsonBright)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(formatInr(res.prizeWon), style = MaterialTheme.typography.labelLarge, color = VerifiedEmerald)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
