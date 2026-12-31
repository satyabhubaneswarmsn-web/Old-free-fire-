package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.Announcement
import com.example.data.NotificationItem
import com.example.data.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorStatePanel
import com.example.ui.components.EsportsTagBadge
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonTint
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PulseRed
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.VeteranGold

@Composable
fun NotificationsScreen(
    notificationsState: UiState<List<NotificationItem>>,
    announcementsState: UiState<List<Announcement>>,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
            }
            Text(
                text = "NOTIFICATIONS",
                style = MaterialTheme.typography.headlineMedium,
                color = PureWhite,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onMarkAllRead) {
                Icon(Icons.Filled.DoneAll, contentDescription = null, tint = PulseRed, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("READ ALL", color = PulseRed, style = MaterialTheme.typography.labelLarge)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (announcements.isNotEmpty()) {
                item {
                    SectionHeader(title = "Official Broadcasts", subtitle = "Events & Archive notices")
                }
                items(announcements, key = { "ann_${it.id}" }) { ann ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = CrimsonTint.copy(alpha = 0.45f),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.6f))
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(CrimsonRed, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Campaign, contentDescription = "Broadcast", tint = PureWhite, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    EsportsTagBadge(ann.tag)
                                    if (ann.pinned) {
                                        EsportsTagBadge("PINNED", ObsidianBlack, VeteranGold, VeteranGold.copy(alpha = 0.5f))
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(ann.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Text(ann.body, style = MaterialTheme.typography.bodySmall, color = SoftWhite)
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(title = "Activity Alerts", subtitle = "Likes, comments & badges")
            }

            when (notificationsState) {
                is UiState.Loading -> item { LoadingStatePanel() }
                is UiState.Error -> item { ErrorStatePanel(notificationsState.message) }
                is UiState.Success -> {
                    if (notificationsState.data.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Filled.Notifications,
                                title = "All Caught Up",
                                message = "Likes, comments, and verified badge alerts will appear here in real time."
                            )
                        }
                    } else {
                        items(notificationsState.data, key = { it.id }) { notif ->
                            val icon = when (notif.type) {
                                "LIKE" -> Icons.Filled.Favorite
                                "COMMENT" -> Icons.Filled.ChatBubble
                                "VERIFIED" -> Icons.Filled.Verified
                                "ANNOUNCEMENT" -> Icons.Filled.Campaign
                                else -> Icons.Filled.Notifications
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { if (!notif.read) onMarkRead(notif.id) },
                                color = if (notif.read) CarbonSurface else CrimsonTint.copy(alpha = 0.35f),
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, if (notif.read) BorderSlate else CrimsonRed.copy(alpha = 0.7f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .background(if (notif.read) BorderSlate else CrimsonRed, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = notif.type, tint = if (notif.type == "VERIFIED") VeteranGold else PureWhite, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(notif.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                        Text(notif.body, style = MaterialTheme.typography.bodySmall, color = SoftWhite)
                                    }
                                    IconButton(onClick = { onDelete(notif.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete notification", tint = MutedSteel)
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
