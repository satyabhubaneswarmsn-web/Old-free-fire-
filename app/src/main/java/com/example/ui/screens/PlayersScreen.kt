package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ERA_YEARS
import com.example.data.SERVER_REGIONS
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorStatePanel
import com.example.ui.components.EsportsTagBadge
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.ReportDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.SelectablePill
import com.example.ui.components.VerifiedVeteranIcon
import com.example.ui.components.esportsFieldColors
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.ElevatedGraphite
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PulseRed
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.VeteranGold

@Composable
fun PlayersScreen(
    currentUserId: String,
    playersState: UiState<List<UserProfile>>,
    onBack: () -> Unit,
    onSubmitReport: (String, String, String) -> Unit
) {
    BackHandler(onBack = onBack)

    var query by remember { mutableStateOf("") }
    var eraFilter by remember { mutableStateOf("ALL") }
    var serverFilter by remember { mutableStateOf("ALL") }
    var selectedPlayer by remember { mutableStateOf<UserProfile?>(null) }
    var reportingPlayer by remember { mutableStateOf<UserProfile?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
            }
            SectionHeader(
                title = "Search Players",
                subtitle = "Find 2018–2022 veterans by IGN, UID, or server",
                modifier = Modifier.weight(1f)
            )
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search IGN, Free Fire UID, weapon...", color = MutedSteel) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search", tint = PulseRed) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear", tint = MutedSteel)
                        }
                    }
                },
                singleLine = true,
                colors = esportsFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("player_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (listOf("ALL") + ERA_YEARS).forEach { year ->
                    SelectablePill(
                        label = year,
                        selected = eraFilter == year,
                        onClick = { eraFilter = year }
                    )
                }
                SERVER_REGIONS.take(6).forEach { srv ->
                    SelectablePill(
                        label = srv,
                        selected = serverFilter == srv,
                        onClick = { serverFilter = if (serverFilter == srv) "ALL" else srv }
                    )
                }
            }
        }

        when (playersState) {
            is UiState.Loading -> LoadingStatePanel("SEARCHING VETERANS...")
            is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStatePanel(playersState.message) }
            is UiState.Success -> {
                val filtered = remember(playersState.data, query, eraFilter, serverFilter) {
                    playersState.data.filter { p ->
                        (eraFilter == "ALL" || p.eraYear == eraFilter) &&
                            (serverFilter == "ALL" || p.server == serverFilter) &&
                            (query.isBlank() ||
                                p.ign.contains(query, ignoreCase = true) ||
                                p.ffUid.contains(query, ignoreCase = true) ||
                                p.favoriteWeapon.contains(query, ignoreCase = true) ||
                                p.favoriteMap.contains(query, ignoreCase = true))
                    }
                }
                if (filtered.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        EmptyStatePanel(
                            icon = Icons.Filled.Groups,
                            title = "No Players Found",
                            message = "Try another IGN, UID, server, or era year filter."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.id.ifBlank { it.userId } }) { player ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedPlayer = player },
                                color = CarbonSurface,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(
                                    1.dp,
                                    if (player.verified) VeteranGold.copy(alpha = 0.5f) else BorderSlate
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PlayerAvatar(
                                        name = player.ign,
                                        photoData = player.photoData,
                                        modifier = Modifier.size(48.dp),
                                        borderColor = if (player.verified) VeteranGold else CrimsonRed
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = player.ign,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = PureWhite,
                                                maxLines = 1
                                            )
                                            if (player.verified) {
                                                Spacer(modifier = Modifier.width(5.dp))
                                                VerifiedVeteranIcon(Modifier.size(16.dp))
                                            }
                                        }
                                        Text(
                                            text = "UID: ${player.ffUid} · ${player.rankPeak}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedSteel
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            EsportsTagBadge(player.eraYear)
                                            EsportsTagBadge(
                                                player.server,
                                                ElevatedGraphite,
                                                SoftWhite,
                                                BorderSlate
                                            )
                                            EsportsTagBadge(
                                                player.favoriteWeapon,
                                                ElevatedGraphite,
                                                VeteranGold,
                                                BorderSlate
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

    selectedPlayer?.let { player ->
        Dialog(
            onDismissRequest = { selectedPlayer = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                color = CarbonSurface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, if (player.verified) VeteranGold else CrimsonRed)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            PlayerAvatar(
                                name = player.ign,
                                photoData = player.photoData,
                                modifier = Modifier.size(64.dp),
                                borderColor = if (player.verified) VeteranGold else CrimsonRed
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(player.ign, style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                                    if (player.verified) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        VerifiedVeteranIcon(Modifier.size(18.dp))
                                    }
                                }
                                Text("UID: ${player.ffUid}", style = MaterialTheme.typography.labelLarge, color = VeteranGold)
                            }
                        }
                        IconButton(onClick = { selectedPlayer = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", tint = PureWhite)
                        }
                    }
                    if (player.bio.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(player.bio, style = MaterialTheme.typography.bodyMedium, color = SoftWhite)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        StatTile("ERA", player.eraYear, Modifier.weight(1f))
                        StatTile("SERVER", player.server, Modifier.weight(1f))
                        StatTile("POSTS", player.postsCount.toString(), Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        StatTile("MAP", player.favoriteMap, Modifier.weight(1f))
                        StatTile("WEAPON", player.favoriteWeapon, Modifier.weight(1f))
                        StatTile("RANK", player.rankPeak, Modifier.weight(1f))
                    }
                    if (player.userId != currentUserId) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            IconButton(
                                onClick = {
                                    reportingPlayer = player
                                    selectedPlayer = null
                                }
                            ) {
                                Icon(Icons.Filled.Flag, contentDescription = "Report player", tint = MutedSteel)
                            }
                        }
                    }
                }
            }
        }
    }

    reportingPlayer?.let { player ->
        ReportDialog(
            targetLabel = "Player",
            onDismiss = { reportingPlayer = null },
            onSubmit = { reason ->
                onSubmitReport("USER", player.userId, reason)
                reportingPlayer = null
            }
        )
    }
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = ElevatedGraphite,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, BorderSlate)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSteel)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = PureWhite, maxLines = 1)
        }
    }
}
