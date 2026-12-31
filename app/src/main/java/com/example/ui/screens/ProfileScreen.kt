package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.MemoryPost
import com.example.data.UiState
import com.example.data.UserPrivateInfo
import com.example.data.UserProfile
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.EsportsTagBadge
import com.example.ui.components.MediaOrFallbackImage
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.VerifiedVeteranIcon
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonTint
import com.example.ui.theme.ElevatedGraphite
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PulseRed
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.VeteranGold

@Composable
fun ProfileScreen(
    currentUserId: String,
    userEmail: String,
    isAdmin: Boolean,
    profile: UserProfile?,
    privateInfo: UserPrivateInfo?,
    memoriesState: UiState<List<MemoryPost>>,
    onEditProfile: () -> Unit,
    onUpdatePrefs: (Boolean, Boolean) -> Unit,
    onOpenPlayers: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdmin: () -> Unit,
    onDeleteMemory: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val myMemories = (memoriesState as? UiState.Success)?.data
        ?.filter { it.userId == currentUserId }
        .orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // --- GAMER CARD ---
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = CarbonSurface,
                border = BorderStroke(1.dp, if (isAdmin) VeteranGold else CrimsonRed.copy(alpha = 0.65f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(CrimsonTint.copy(alpha = 0.55f), CarbonSurface)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PlayerAvatar(
                                name = profile?.ign ?: "FF",
                                photoData = profile?.photoData.orEmpty(),
                                modifier = Modifier.size(68.dp),
                                borderColor = if (profile?.verified == true || isAdmin) VeteranGold else CrimsonRed
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = profile?.ign ?: "Survivor",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = PureWhite,
                                        maxLines = 1
                                    )
                                    if (profile?.verified == true) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        VerifiedVeteranIcon(Modifier.size(18.dp))
                                    }
                                }
                                Text(
                                    text = "UID: ${profile?.ffUid ?: "Not set"}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = VeteranGold
                                )
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSteel,
                                    maxLines = 1
                                )
                            }
                        }

                        if (!profile?.bio.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(profile?.bio.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = SoftWhite)
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            StatTile("ERA", profile?.eraYear ?: "2018", Modifier.weight(1f))
                            StatTile("SERVER", profile?.server ?: "IND", Modifier.weight(1f))
                            StatTile("POSTS", myMemories.size.toString(), Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            StatTile("MAP", profile?.favoriteMap ?: "Bermuda", Modifier.weight(1f))
                            StatTile("WEAPON", profile?.favoriteWeapon ?: "MP40", Modifier.weight(1f))
                            StatTile("RANK", profile?.rankPeak ?: "Heroic", Modifier.weight(1f))
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = onEditProfile,
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = PureWhite),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(1f).testTag("edit_profile_btn")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("EDIT PROFILE")
                            }
                            if (isAdmin) {
                                EsportsTagBadge(
                                    text = "ADMIN",
                                    containerColor = VeteranGold,
                                    contentColor = ObsidianBlack,
                                    borderColor = VeteranGold,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- QUICK HUB BUTTONS ---
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onOpenPlayers,
                    border = BorderStroke(1.dp, BorderSlate),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Groups, contentDescription = null, tint = PulseRed, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PLAYERS", color = PureWhite)
                }
                OutlinedButton(
                    onClick = onOpenNotifications,
                    border = BorderStroke(1.dp, BorderSlate),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, tint = PulseRed, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ALERTS", color = PureWhite)
                }
            }
        }

        // --- ADMIN PANEL ENTRY ---
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = if (isAdmin) ElevatedGraphite else CarbonSurface,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, if (isAdmin) VeteranGold.copy(alpha = 0.7f) else BorderSlate),
                onClick = onOpenAdmin
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.AdminPanelSettings,
                        contentDescription = "Admin Panel",
                        tint = if (isAdmin) VeteranGold else MutedSteel,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ADMIN PANEL",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                        Text(
                            text = if (isAdmin) "Manage vault, players, reports & broadcasts" else "Restricted to verified administrators",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSteel
                        )
                    }
                    if (isAdmin) {
                        EsportsTagBadge("OPEN", VeteranGold, ObsidianBlack, VeteranGold)
                    }
                }
            }
        }

        // --- NOTIFICATION PREFERENCES ---
        item {
            val notifyComments = privateInfo?.notifyComments ?: true
            val notifyAnnouncements = privateInfo?.notifyAnnouncements ?: true
            Surface(
                color = CarbonSurface,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, BorderSlate),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("ALERT PREFERENCES", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Comments & Likes", style = MaterialTheme.typography.bodyMedium, color = SoftWhite)
                        Switch(
                            checked = notifyComments,
                            onCheckedChange = { onUpdatePrefs(it, notifyAnnouncements) },
                            colors = SwitchDefaults.colors(checkedTrackColor = CrimsonRed)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Official Event Broadcasts", style = MaterialTheme.typography.bodyMedium, color = SoftWhite)
                        Switch(
                            checked = notifyAnnouncements,
                            onCheckedChange = { onUpdatePrefs(notifyComments, it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = CrimsonRed)
                        )
                    }
                }
            }
        }

        // --- MY MEMORIES ---
        item {
            SectionHeader(title = "My Uploads", subtitle = "${myMemories.size} memories shared")
        }
        if (myMemories.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.PhotoLibrary,
                    title = "No Uploads Yet",
                    message = "Visit the Feed tab to post your classic screenshots and video clips."
                )
            }
        } else {
            items(myMemories, key = { it.id }) { post ->
                Surface(
                    color = CarbonSurface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(6.dp))
                        ) {
                            MediaOrFallbackImage(
                                mediaData = post.mediaData,
                                fallbackKey = "hero",
                                contentDescription = post.title,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(post.title, style = MaterialTheme.typography.titleMedium, color = PureWhite, maxLines = 1)
                            Text(
                                "${post.eraYear} · ${post.likesCount} likes · ${post.commentsCount} comments",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSteel
                            )
                        }
                        IconButton(onClick = { onDeleteMemory(post.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = MutedSteel)
                        }
                    }
                }
            }
        }

        // --- SIGN OUT ---
        item {
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, CrimsonRed),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = PulseRed)
                Spacer(modifier = Modifier.width(8.dp))
                Text("SIGN OUT", color = PulseRed, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
