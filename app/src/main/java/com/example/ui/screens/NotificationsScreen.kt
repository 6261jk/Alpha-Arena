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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.AppNotification
import com.example.data.LocalStrings
import com.example.data.UiState
import com.example.ui.components.ArenaBackHeader
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LoadingArenaBox
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.GoldBright
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald

@Composable
fun NotificationsScreen(
    notificationsState: UiState<List<AppNotification>>,
    onBack: () -> Unit
) {
    val strings = LocalStrings.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        ArenaBackHeader(title = strings.notificationsTitle, onBack = onBack)

        when (notificationsState) {
            is UiState.Loading -> LoadingArenaBox()
            is UiState.Error -> ErrorBanner(notificationsState.message, Modifier.padding(16.dp))
            is UiState.Success -> {
                val list = notificationsState.data
                if (list.isEmpty()) {
                    EmptyArenaState(
                        icon = Icons.Default.Notifications,
                        title = strings.noNotificationsTitle,
                        body = strings.noNotificationsBody,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(list, key = { it.id }) { n ->
                            val (icon, color) = when (n.category) {
                                "MATCH" -> Icons.Default.SportsEsports to CrimsonBright
                                "WALLET" -> Icons.Default.AccountBalanceWallet to VerifiedEmerald
                                "RESULT" -> Icons.Default.EmojiEvents to GoldBright
                                else -> Icons.Default.Campaign to GoldBright
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ObsidianCard,
                                border = BorderStroke(1.dp, ObsidianBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(icon, contentDescription = null, tint = color)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = n.localizedTitle(strings.langCode),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            StatusPill(n.category, color)
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = n.localizedMessage(strings.langCode),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = formatTimestamp(n.createdAt?.seconds),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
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
}
