package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.Announcement
import com.example.data.AnnouncementTag
import com.example.data.ArchiveCategory
import com.example.data.ArchiveItem
import com.example.data.ERA_YEARS
import com.example.data.MemoryPost
import com.example.data.ModerationReport
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.EsportsTagBadge
import com.example.ui.components.SelectablePill
import com.example.ui.components.esportsFieldColors
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonTint
import com.example.ui.theme.ElevatedGraphite
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PulseRed
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.VeteranGold

private enum class AdminTab(val label: String) {
    OVERVIEW("Overview"),
    VAULT("Vault CRUD"),
    MODERATION("Moderation"),
    PLAYERS("Players"),
    BROADCASTS("Broadcasts")
}

@Composable
fun AdminPanelScreen(
    isAdmin: Boolean,
    userEmail: String,
    isBusy: Boolean,
    dashboardCounts: Triple<Int, Int, Int>,
    archiveState: UiState<List<ArchiveItem>>,
    memoriesState: UiState<List<MemoryPost>>,
    playersState: UiState<List<UserProfile>>,
    reportsState: UiState<List<ModerationReport>>,
    announcementsState: UiState<List<Announcement>>,
    onSeedCatalog: () -> Unit,
    onSaveArchiveItem: (
        itemId: String?,
        category: ArchiveCategory,
        title: String,
        subtitle: String,
        description: String,
        eraYear: String,
        rarity: String,
        statPrimary: String,
        statSecondary: String,
        externalUrl: String,
        imageKey: String,
        mediaData: String,
        featured: Boolean,
        status: String,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onDeleteArchiveItem: (String) -> Unit,
    onUpdateMemory: (String, Boolean, String) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onSetPlayerFlags: (String, Boolean, Boolean) -> Unit,
    onResolveReport: (String, String) -> Unit,
    onCreateAnnouncement: (String, String, AnnouncementTag, Boolean, () -> Unit) -> Unit,
    onTogglePinAnnouncement: (String, Boolean) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableStateOf(AdminTab.OVERVIEW) }
    var editingArchiveItem by remember { mutableStateOf<ArchiveItem?>(null) }
    var showArchiveModal by remember { mutableStateOf(false) }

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
            Column(modifier = Modifier.weight(1f)) {
                Text("ADMIN COMMAND CENTER", style = MaterialTheme.typography.headlineMedium, color = VeteranGold)
                Text("Free Fire Old Era Moderation & Vault", style = MaterialTheme.typography.bodySmall, color = MutedSteel)
            }
        }

        if (!isAdmin) {
            Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                EmptyStatePanel(
                    icon = Icons.Filled.Lock,
                    title = "Admin Access Restricted",
                    message = "Signed in as $userEmail. Only verified administrators configured in Firestore security rules can access moderation and vault controls."
                )
            }
            return
        }

        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminTab.entries.forEach { tab ->
                SelectablePill(
                    label = tab.label,
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (selectedTab) {
            AdminTab.OVERVIEW -> {
                val (playerCount, memoryCount, openReports) = dashboardCounts
                val archiveCloudCount = (archiveState as? UiState.Success)?.data?.count { !it.bundled } ?: 0
                val annCount = (announcementsState as? UiState.Success)?.data?.size ?: 0
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            StatTile("PLAYERS", playerCount.toString(), Modifier.weight(1f))
                            StatTile("MEMORIES", memoryCount.toString(), Modifier.weight(1f))
                            StatTile("REPORTS", openReports.toString(), Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            StatTile("CLOUD VAULT", archiveCloudCount.toString(), Modifier.weight(1f))
                            StatTile("ALERTS", annCount.toString(), Modifier.weight(1f))
                        }
                    }
                    item {
                        Surface(
                            color = CarbonSurface,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, VeteranGold.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("SEED CLASSIC ARCHIVE", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Push the built-in 2018–2022 Old Players, Bundles, Maps, Weapons, Events, and Videos into Cloud Firestore so all entries are cloud-editable.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSteel
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = onSeedCatalog,
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("SYNC CLASSIC ARCHIVE TO CLOUD")
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.VAULT -> {
                val items = (archiveState as? UiState.Success)?.data.orEmpty()
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                        Button(
                            onClick = { editingArchiveItem = null; showArchiveModal = true },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ADD NEW ARCHIVE ITEM")
                        }
                    }
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(items, key = { it.id }) { item ->
                            Surface(
                                color = CarbonSurface,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, if (item.bundled) BorderSlate else CrimsonRed.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            EsportsTagBadge(item.category)
                                            EsportsTagBadge(item.eraYear, ObsidianBlack, VeteranGold, BorderSlate)
                                            if (item.bundled) EsportsTagBadge("SEED", ElevatedGraphite, MutedSteel, BorderSlate)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                        Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MutedSteel, maxLines = 1)
                                    }
                                    if (!item.bundled) {
                                        IconButton(onClick = { editingArchiveItem = item; showArchiveModal = true }) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = VeteranGold)
                                        }
                                        IconButton(onClick = { onDeleteArchiveItem(item.id) }) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = PulseRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.MODERATION -> {
                val reports = (reportsState as? UiState.Success)?.data.orEmpty()
                val memories = (memoriesState as? UiState.Success)?.data.orEmpty()
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Text("MODERATION REPORTS (${reports.count { it.status == "OPEN" }} OPEN)", style = MaterialTheme.typography.titleMedium, color = VeteranGold)
                    }
                    if (reports.isEmpty()) {
                        item {
                            Text("No reports submitted yet.", style = MaterialTheme.typography.bodySmall, color = MutedSteel)
                        }
                    } else {
                        items(reports, key = { it.id }) { report ->
                            Surface(
                                color = CarbonSurface,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, if (report.status == "OPEN") PulseRed else BorderSlate),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        EsportsTagBadge(report.targetType)
                                        EsportsTagBadge(report.status, ElevatedGraphite, if (report.status == "OPEN") PulseRed else EmeraldLive, BorderSlate)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(report.reason, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                                    if (report.status == "OPEN") {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { onResolveReport(report.id, "RESOLVED") },
                                                border = BorderStroke(1.dp, EmeraldLive)
                                            ) {
                                                Text("RESOLVE", color = EmeraldLive)
                                            }
                                            OutlinedButton(
                                                onClick = { onResolveReport(report.id, "DISMISSED") },
                                                border = BorderStroke(1.dp, BorderSlate)
                                            ) {
                                                Text("DISMISS", color = MutedSteel)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("COMMUNITY MEMORIES (${memories.size})", style = MaterialTheme.typography.titleMedium, color = VeteranGold)
                    }
                    items(memories, key = { "mod_${it.id}" }) { mem ->
                        Surface(
                            color = CarbonSurface,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, BorderSlate),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mem.title, style = MaterialTheme.typography.titleMedium, color = PureWhite, maxLines = 1)
                                    Text("${mem.authorName} · ${mem.status}", style = MaterialTheme.typography.bodySmall, color = MutedSteel)
                                }
                                IconButton(onClick = { onUpdateMemory(mem.id, !mem.featured, "ACTIVE") }) {
                                    Icon(Icons.Filled.PushPin, contentDescription = "Pin", tint = if (mem.featured) VeteranGold else MutedSteel)
                                }
                                IconButton(onClick = { onDeleteMemory(mem.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = PulseRed)
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.PLAYERS -> {
                val players = (playersState as? UiState.Success)?.data.orEmpty()
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(players, key = { it.id.ifBlank { it.userId } }) { p ->
                        Surface(
                            color = CarbonSurface,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, if (p.banned) PulseRed else BorderSlate),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${p.ign} (${p.server})", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                    Text("UID: ${p.ffUid} · ${p.eraYear}", style = MaterialTheme.typography.bodySmall, color = MutedSteel)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (p.verified) EsportsTagBadge("VERIFIED", ObsidianBlack, VeteranGold, VeteranGold)
                                        if (p.banned) EsportsTagBadge("BANNED", CrimsonTint, PulseRed, PulseRed)
                                    }
                                }
                                IconButton(onClick = { onSetPlayerFlags(p.userId, !p.verified, p.banned) }) {
                                    Icon(
                                        if (p.verified) Icons.Filled.CheckCircle else Icons.Filled.Verified,
                                        contentDescription = "Toggle verify",
                                        tint = if (p.verified) VeteranGold else MutedSteel
                                    )
                                }
                                IconButton(onClick = { onSetPlayerFlags(p.userId, p.verified, !p.banned) }) {
                                    Icon(
                                        Icons.Filled.Block,
                                        contentDescription = "Toggle ban",
                                        tint = if (p.banned) PulseRed else MutedSteel
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.BROADCASTS -> {
                var title by remember { mutableStateOf("") }
                var body by remember { mutableStateOf("") }
                var tag by remember { mutableStateOf(AnnouncementTag.EVENT) }
                var pinned by remember { mutableStateOf(true) }
                val anns = (announcementsState as? UiState.Success)?.data.orEmpty()

                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Surface(
                            color = CarbonSurface,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("NEW BROADCAST", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = title,
                                    onValueChange = { title = it.take(80) },
                                    label = { Text("Headline *") },
                                    singleLine = true,
                                    colors = esportsFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = body,
                                    onValueChange = { body = it.take(500) },
                                    label = { Text("Announcement Message *") },
                                    colors = esportsFieldColors(),
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    AnnouncementTag.entries.forEach { t ->
                                        SelectablePill(t.label, selected = tag == t, onClick = { tag = t })
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = pinned,
                                        onCheckedChange = { pinned = it },
                                        colors = CheckboxDefaults.colors(checkedColor = CrimsonRed)
                                    )
                                    Text("Pin to top of Home Screen", color = SoftWhite, style = MaterialTheme.typography.bodySmall)
                                }
                                Button(
                                    onClick = {
                                        onCreateAnnouncement(title, body, tag, pinned) {
                                            title = ""
                                            body = ""
                                        }
                                    },
                                    enabled = !isBusy && title.trim().length >= 2 && body.trim().length >= 4,
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("PUBLISH BROADCAST")
                                }
                            }
                        }
                    }
                    items(anns, key = { it.id }) { ann ->
                        Surface(
                            color = CarbonSurface,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, BorderSlate),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    EsportsTagBadge(ann.tag)
                                    Text(ann.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                    Text(ann.body, style = MaterialTheme.typography.bodySmall, color = MutedSteel, maxLines = 2)
                                }
                                IconButton(onClick = { onTogglePinAnnouncement(ann.id, !ann.pinned) }) {
                                    Icon(Icons.Filled.PushPin, contentDescription = "Pin", tint = if (ann.pinned) VeteranGold else MutedSteel)
                                }
                                IconButton(onClick = { onDeleteAnnouncement(ann.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = PulseRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showArchiveModal) {
        ArchiveEditorDialog(
            existing = editingArchiveItem,
            isBusy = isBusy,
            onDismiss = { showArchiveModal = false },
            onSave = { cat, title, subtitle, desc, era, rarity, stat1, stat2, url, imgKey, featured ->
                onSaveArchiveItem(
                    editingArchiveItem?.id,
                    cat,
                    title,
                    subtitle,
                    desc,
                    era,
                    rarity,
                    stat1,
                    stat2,
                    url,
                    imgKey,
                    editingArchiveItem?.mediaData.orEmpty(),
                    featured,
                    "ACTIVE"
                ) { ok -> if (ok) showArchiveModal = false }
            }
        )
    }
}

@Composable
private fun ArchiveEditorDialog(
    existing: ArchiveItem?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        ArchiveCategory,
        String,
        String,
        String,
        String,
        String,
        String,
        String,
        String,
        String,
        Boolean
    ) -> Unit
) {
    var category by remember { mutableStateOf(existing?.let { ArchiveCategory.fromWire(it.category) } ?: ArchiveCategory.BUNDLE) }
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var subtitle by remember { mutableStateOf(existing?.subtitle.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var eraYear by remember { mutableStateOf(existing?.eraYear ?: "2018") }
    var rarity by remember { mutableStateOf(existing?.rarity ?: "LEGENDARY") }
    var stat1 by remember { mutableStateOf(existing?.statPrimary.orEmpty()) }
    var stat2 by remember { mutableStateOf(existing?.statSecondary.orEmpty()) }
    var externalUrl by remember { mutableStateOf(existing?.externalUrl.orEmpty()) }
    var imageKey by remember { mutableStateOf(existing?.imageKey ?: "bundles") }
    var featured by remember { mutableStateOf(existing?.featured ?: false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            color = CarbonSurface,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, CrimsonRed)
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (existing == null) "ADD ARCHIVE ITEM" else "EDIT ARCHIVE ITEM", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close", tint = PureWhite) }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ArchiveCategory.entries.forEach { cat ->
                        SelectablePill(cat.label, selected = category == cat, onClick = { category = cat })
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = title, onValueChange = { title = it.take(80) }, label = { Text("Title *") }, colors = esportsFieldColors(), modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it.take(120) }, label = { Text("Subtitle") }, colors = esportsFieldColors(), modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = description, onValueChange = { description = it.take(1000) }, label = { Text("Description *") }, colors = esportsFieldColors(), minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ERA_YEARS.forEach { y -> SelectablePill(y, selected = eraYear == y, onClick = { eraYear = y }) }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = rarity, onValueChange = { rarity = it.take(30) }, label = { Text("Rarity / Badge") }, colors = esportsFieldColors(), modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = stat1, onValueChange = { stat1 = it.take(60) }, label = { Text("Primary Stat") }, colors = esportsFieldColors(), modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = stat2, onValueChange = { stat2 = it.take(60) }, label = { Text("Secondary Stat") }, colors = esportsFieldColors(), modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = externalUrl, onValueChange = { externalUrl = it.take(400) }, label = { Text("Optional Video/Link URL") }, colors = esportsFieldColors(), modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("hero", "map", "bundles", "weapons").forEach { key ->
                        SelectablePill(key, selected = imageKey == key, onClick = { imageKey = key })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = featured, onCheckedChange = { featured = it }, colors = CheckboxDefaults.colors(checkedColor = CrimsonRed))
                    Text("Feature in Hall of Nostalgia", color = SoftWhite)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onSave(category, title, subtitle, description, eraYear, rarity, stat1, stat2, externalUrl, imageKey, featured) },
                    enabled = !isBusy && title.trim().length >= 2 && description.trim().length >= 4,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("SAVE ARCHIVE ITEM")
                }
            }
        }
    }
}
