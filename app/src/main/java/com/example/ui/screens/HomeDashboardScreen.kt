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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LeaderboardEntry
import com.example.data.LocalStrings
import com.example.data.Registration
import com.example.data.Tournament
import com.example.data.TournamentStatus
import com.example.data.UiState
import com.example.data.Wallet
import com.example.ui.components.AlphaImage
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.LoadingArenaBox
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TournamentCard
import com.example.ui.components.formatInr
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
fun HomeDashboardScreen(
    tournamentsState: UiState<List<Tournament>>,
    registrationsState: UiState<List<Registration>>,
    walletState: UiState<Wallet?>,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    isAdmin: Boolean,
    currentLang: String,
    onToggleLanguage: (String) -> Unit,
    onOpenTournament: (String) -> Unit,
    onOpenFree: () -> Unit,
    onOpenPaid: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    val strings = LocalStrings.current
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
    val walletBalance = (walletState as? UiState.Success)?.data?.balance ?: 0.0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlphaImage(
                    drawableRes = R.drawable.icon_alpha_arena,
                    contentDescription = "ALPHA ARENA",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ALPHA ARENA",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = strings.tagline,
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldCore,
                        maxLines = 1
                    )
                }
                LanguageTogglePill(currentLang = currentLang, onToggle = onToggleLanguage)
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("open_notifications_button")
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = strings.notificationsTitle, tint = GoldBright)
                }
                if (isAdmin) {
                    IconButton(
                        onClick = onOpenAdmin,
                        modifier = Modifier.testTag("open_admin_button")
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = strings.adminPanelTitle, tint = CrimsonBright)
                    }
                }
            }
        }

        // Hero Banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, GoldCore.copy(alpha = 0.45f)),
                color = ObsidianCard
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                ) {
                    AlphaImage(
                        drawableRes = R.drawable.img_hero_arena,
                        contentDescription = "Free Fire Championship",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        ObsidianVoid.copy(alpha = 0.92f),
                                        ObsidianVoid.copy(alpha = 0.45f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(18.dp)
                            .fillMaxWidth(0.75f)
                    ) {
                        StatusPill("GARENA FREE FIRE", CrimsonBright)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (currentLang == "hi") "बड़े मुकाबले। रियल इनाम।" else "RISE. CLUTCH. CONQUER.",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (currentLang == "hi") "सोलो, डुओ और स्क्वाड लाइव टूर्नामेंट" else "Solo, Duo & Squad live BR and Clash Squad brackets.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onOpenPaid,
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonCore),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("hero_paid_cta")
                            ) {
                                Text(strings.navPaid, style = MaterialTheme.typography.labelLarge)
                            }
                            Surface(
                                onClick = onOpenWallet,
                                color = ObsidianCardElevated.copy(alpha = 0.9f),
                                border = BorderStroke(1.dp, GoldCore.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.AccountBalanceWallet,
                                        contentDescription = strings.walletBalance,
                                        tint = GoldBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        formatInr(walletBalance),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = GoldBright
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Category Grid
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickCategoryTile(
                    title = strings.navFree,
                    subtitle = "₹0 ENTRY",
                    icon = Icons.Default.SportsEsports,
                    accent = VerifiedEmerald,
                    onClick = onOpenFree,
                    modifier = Modifier.weight(1f)
                )
                QuickCategoryTile(
                    title = strings.navPaid,
                    subtitle = "PRO POOLS",
                    icon = Icons.Default.Paid,
                    accent = GoldCore,
                    onClick = onOpenPaid,
                    modifier = Modifier.weight(1f)
                )
                QuickCategoryTile(
                    title = strings.navRanks,
                    subtitle = "TOP 10",
                    icon = Icons.Default.EmojiEvents,
                    accent = CrimsonBright,
                    onClick = onOpenLeaderboard,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Admin Shortcut Banner if authorized
        if (isAdmin) {
            item {
                Surface(
                    onClick = onOpenAdmin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("admin_banner_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = CrimsonCore.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CrimsonBright.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = CrimsonBright)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.adminPanelTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                "Manage tournaments, verify UTR payments, rooms & results",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        StatusPill("ADMIN", GoldBright)
                    }
                }
            }
        }

        // Tournament Content
        when (tournamentsState) {
            is UiState.Loading -> item { LoadingArenaBox() }
            is UiState.Error -> item {
                ErrorBanner(
                    message = tournamentsState.message,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            is UiState.Success -> {
                val all = tournamentsState.data
                val live = all.filter { it.statusEnum == TournamentStatus.LIVE }
                val upcoming = all.filter { it.statusEnum == TournamentStatus.UPCOMING }

                if (live.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = strings.liveNow,
                            accentColor = CrimsonBright,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(live, key = { it.id }) { t ->
                                TournamentCard(
                                    tournament = t,
                                    isJoined = joinedIds.contains(t.id),
                                    nowMillis = nowMillis,
                                    onClick = { onOpenTournament(t.id) },
                                    modifier = Modifier.width(320.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = strings.upcomingTournaments,
                        accentColor = GoldCore,
                        actionLabel = strings.viewAll,
                        onAction = onOpenPaid,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                if (upcoming.isEmpty() && live.isEmpty()) {
                    item {
                        EmptyArenaState(
                            icon = Icons.Default.SportsEsports,
                            title = strings.noTournamentsTitle,
                            body = strings.noTournamentsBody,
                            actionLabel = if (isAdmin) strings.openAdminCta else null,
                            onAction = if (isAdmin) onOpenAdmin else null,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    items(upcoming.take(6), key = { it.id }) { t ->
                        TournamentCard(
                            tournament = t,
                            isJoined = joinedIds.contains(t.id),
                            nowMillis = nowMillis,
                            onClick = { onOpenTournament(t.id) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }

        // Recent Winners from Verified Leaderboard
        item {
            SectionHeader(
                title = strings.recentWinners,
                accentColor = GoldBright,
                actionLabel = strings.viewAll,
                onAction = onOpenLeaderboard,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        when (leaderboardState) {
            is UiState.Success -> {
                val top = leaderboardState.data.take(3)
                if (top.isEmpty()) {
                    item {
                        EmptyArenaState(
                            icon = Icons.Default.Stars,
                            title = strings.noLeaderboardTitle,
                            body = strings.noLeaderboardBody,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    items(top, key = { it.userId }) { entry ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, ObsidianBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PlayerAvatarBadge(entry.avatarId, size = 40.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.playerName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${entry.totalWins} wins • ${entry.totalKills} kills",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                Text(
                                    text = formatInr(entry.totalEarnings),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = GoldBright
                                )
                            }
                        }
                    }
                }
            }
            is UiState.Loading -> item { LoadingArenaBox() }
            is UiState.Error -> item {
                ErrorBanner(leaderboardState.message, Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}

@Composable
private fun QuickCategoryTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1
            )
        }
    }
}
