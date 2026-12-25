package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.LocalStrings
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.StatMetricTile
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

@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile?>,
    isAdmin: Boolean,
    currentLang: String,
    isBusy: Boolean,
    onToggleLanguage: (String) -> Unit,
    onSaveProfile: (username: String, ffUid: String, mobile: String, avatarId: Int) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalStrings.current
    val profile = (profileState as? UiState.Success)?.data

    var username by remember { mutableStateOf("") }
    var ffUid by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var avatarId by remember { mutableIntStateOf(0) }

    LaunchedEffect(profile?.userId, profile?.updatedAt) {
        if (profile != null) {
            username = profile.username
            ffUid = profile.freeFireUid
            mobile = profile.mobileNumber
            avatarId = profile.avatarId
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(strings.profileTitle, style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                LanguageTogglePill(currentLang = currentLang, onToggle = onToggleLanguage)
            }
        }

        // Player Summary
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, GoldCore.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PlayerAvatarBadge(avatarId, size = 60.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile?.username ?: "Player", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                            Text(profile?.email ?: "", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            if (profile?.freeFireUid?.isNotBlank() == true) {
                                Text("FF UID: ${profile.freeFireUid}", style = MaterialTheme.typography.labelMedium, color = GoldBright)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatMetricTile("MATCHES", (profile?.matchesPlayed ?: 0).toString(), TextPrimary, Modifier.weight(1f))
                        StatMetricTile("KILLS", (profile?.totalKills ?: 0).toString(), CrimsonBright, Modifier.weight(1f))
                        StatMetricTile("BOOYAH", (profile?.totalWins ?: 0).toString(), GoldBright, Modifier.weight(1f))
                    }
                }
            }
        }

        // Edit Profile Form
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("CHOOSE AVATAR EMBLEM", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        (0..5).forEach { id ->
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .border(
                                        width = if (avatarId == id) 2.5.dp else 0.dp,
                                        color = if (avatarId == id) GoldBright else ObsidianCard,
                                        shape = CircleShape
                                    )
                                    .clickable { avatarId = id }
                                    .padding(4.dp)
                            ) {
                                PlayerAvatarBadge(avatarId = id, size = 44.dp)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text(strings.usernameLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_username_input")
                    )
                    OutlinedTextField(
                        value = ffUid,
                        onValueChange = { ffUid = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.freeFireUidLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_ffuid_input")
                    )
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it.filter { ch -> ch.isDigit() || ch == '+' } },
                        label = { Text(strings.mobileNumberLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { onSaveProfile(username, ffUid, mobile, avatarId) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonCore),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_profile_button")
                    ) {
                        Text(strings.saveProfile, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Quick Links
        if (isAdmin) {
            item {
                Surface(
                    onClick = onOpenAdmin,
                    shape = RoundedCornerShape(14.dp),
                    color = CrimsonCore.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CrimsonBright)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = CrimsonBright)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(strings.adminPanelTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    onClick = onOpenNotifications,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = GoldBright)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.notificationsTitle, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    }
                }
                Surface(
                    onClick = onOpenSupport,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.HelpOutline, contentDescription = null, tint = VerifiedEmerald)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("SUPPORT", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, CrimsonBright.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = CrimsonBright)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.logout, color = CrimsonBright, style = MaterialTheme.typography.labelLarge)
            }
        }

        item {
            Text(
                text = "ALPHA ARENA • Free Fire Esports • ${strings.tagline}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}
