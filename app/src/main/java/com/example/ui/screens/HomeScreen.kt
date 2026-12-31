package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.APP_TAGLINE
import com.example.data.Announcement
import com.example.data.ArchiveCategory
import com.example.data.ArchiveItem
import com.example.data.MemoryPost
import com.example.data.OldEraCatalog
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.CrimsonAccentDivider
import com.example.ui.components.EsportsTagBadge
import com.example.ui.components.LocalArtworkImage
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
fun HomeScreen(
    myProfile: UserProfile?,
    isAdmin: Boolean,
    unreadCount: Int,
    archiveState: UiState<List<ArchiveItem>>,
    announcementsState: UiState<List<Announcement>>,
    memoriesState: UiState<List<MemoryPost>>,
    onOpenCategory: (ArchiveCategory) -> Unit,
    onOpenFeed: () -> Unit,
    onOpenSearchPlayers: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenProfile: () -> Unit
) {
    var selectedYear by remember { mutableStateOf("2018") }
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateIn = true }

    val featuredArchive = remember(archiveState) {
        (archiveState as? UiState.Success)?.data?.filter { it.featured }?.take(8)
            ?: OldEraCatalog.items.filter { it.featured }.take(8)
    }
    val pinnedAnnouncements = remember(announcementsState) {
        (announcementsState as? UiState.Success)?.data?.take(2).orEmpty()
    }
    val recentMemories = remember(memoriesState) {
        (memoriesState as? UiState.Success)?.data?.take(4).orEmpty()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // --- TOP ESPORTS BAR ---
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(onClick = onOpenProfile)
                ) {
                    PlayerAvatar(
                        name = myProfile?.ign ?: "FF",
                        photoData = myProfile?.photoData.orEmpty(),
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = myProfile?.ign?.uppercase() ?: "OLD ERA SURVIVOR",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                maxLines = 1
                            )
                            if (myProfile?.verified == true) {
                                Spacer(modifier = Modifier.width(4.dp))
                                VerifiedVeteranIcon(Modifier.size(14.dp))
                            }
                        }
                        Text(
                            text = "CLASS OF ${myProfile?.eraYear ?: "2018"} · ${myProfile?.server ?: "GLOBAL"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = VeteranGold
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenSearchPlayers,
                        modifier = Modifier.testTag("home_search_players_btn")
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "Search players", tint = PureWhite)
                    }
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_btn")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge(containerColor = CrimsonRed, contentColor = PureWhite) {
                                        Text(if (unreadCount > 9) "9+" else unreadCount.toString())
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = PureWhite)
                        }
                    }
                    if (isAdmin) {
                        IconButton(
                            onClick = onOpenAdmin,
                            modifier = Modifier.testTag("home_admin_btn")
                        ) {
                            Icon(
                                Icons.Filled.AdminPanelSettings,
                                contentDescription = "Admin Panel",
                                tint = VeteranGold
                            )
                        }
                    }
                }
            }
        }

        // --- HERO BANNER ---
        item {
            AnimatedVisibility(
                visible = animateIn,
                enter = fadeIn() + slideInVertically(initialOffsetY = { 24 })
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = MaterialTheme.shapes.large,
                    color = CarbonSurface,
                    border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.55f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(225.dp)
                    ) {
                        LocalArtworkImage(
                            resId = R.drawable.img_hero_old_era,
                            contentDescription = "Free Fire Old Era Hero Banner",
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0.0f to ObsidianBlack.copy(alpha = 0.94f),
                                        0.58f to ObsidianBlack.copy(alpha = 0.65f),
                                        1.0f to Color.Transparent
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                EsportsTagBadge(
                                    text = "2018 – 2022",
                                    containerColor = CrimsonRed,
                                    contentColor = PureWhite,
                                    borderColor = PulseRed
                                )
                                EsportsTagBadge(
                                    text = "CLASSIC VAULT",
                                    containerColor = ObsidianBlack.copy(alpha = 0.8f),
                                    contentColor = VeteranGold,
                                    borderColor = VeteranGold.copy(alpha = 0.5f)
                                )
                            }
                            Column {
                                Text(
                                    text = "FREE FIRE",
                                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp, letterSpacing = 2.sp),
                                    color = PureWhite
                                )
                                Text(
                                    text = "OLD ERA",
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 34.sp, letterSpacing = 3.sp),
                                    color = PulseRed
                                )
                                Text(
                                    text = APP_TAGLINE,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = VeteranGold
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = onOpenFeed,
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = PureWhite),
                                    shape = CutCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("hero_share_memory_btn")
                                ) {
                                    Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("SHARE A MEMORY", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- PINNED ANNOUNCEMENTS ---
        if (pinnedAnnouncements.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pinnedAnnouncements.forEach { ann ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenNotifications),
                            color = CrimsonTint.copy(alpha = 0.45f),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(CrimsonRed, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Campaign, contentDescription = "Announcement", tint = PureWhite, modifier = Modifier.size(20.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        EsportsTagBadge(text = ann.tag)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = ann.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PureWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = ann.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SoftWhite.copy(alpha = 0.85f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- VAULT CATEGORIES GRID ---
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionHeader(
                    title = "Old Era Vault",
                    subtitle = "Explore every legend, skin, map & weapon from 2018–2022"
                )
                Spacer(modifier = Modifier.height(12.dp))
                val tiles = listOf(
                    VaultTileData(ArchiveCategory.PLAYER, "OLD PLAYERS", "Icons & Legends", Icons.Filled.Star, "hero"),
                    VaultTileData(ArchiveCategory.BUNDLE, "OLD BUNDLES", "Sakura · Hip Hop", Icons.Filled.Checkroom, "bundles"),
                    VaultTileData(ArchiveCategory.MAP, "OLD MAPS", "Bermuda · Peak", Icons.Filled.Map, "map"),
                    VaultTileData(ArchiveCategory.WEAPON, "OLD WEAPONS", "MP40 · M1887", Icons.Filled.Shield, "weapons"),
                    VaultTileData(ArchiveCategory.EVENT, "OLD EVENTS", "FFWS · Collab", Icons.Filled.EmojiEvents, "hero"),
                    VaultTileData(ArchiveCategory.VIDEO, "OLD VIDEOS", "Classic Clips", Icons.Filled.PlayCircle, "map")
                )
                tiles.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { tile ->
                            VaultCategoryTile(
                                data = tile,
                                onClick = { onOpenCategory(tile.category) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("vault_tile_${tile.category.wire.lowercase()}")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }

        // --- FEATURED ARCHIVE CAROUSEL ---
        item {
            Column {
                SectionHeader(
                    title = "Hall of Nostalgia",
                    subtitle = "Most loved throwback highlights",
                    actionLabel = "All",
                    onAction = { onOpenCategory(ArchiveCategory.BUNDLE) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(featuredArchive, key = { it.id }) { item ->
                        Surface(
                            modifier = Modifier
                                .width(220.dp)
                                .clickable { onOpenCategory(ArchiveCategory.fromWire(item.category)) },
                            color = CarbonSurface,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, BorderSlate)
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                ) {
                                    MediaOrFallbackImage(
                                        mediaData = item.mediaData,
                                        fallbackKey = item.imageKey,
                                        contentDescription = item.title,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.85f))
                                                )
                                            )
                                    )
                                    EsportsTagBadge(
                                        text = item.eraYear,
                                        containerColor = ObsidianBlack.copy(alpha = 0.85f),
                                        contentColor = VeteranGold,
                                        borderColor = VeteranGold.copy(alpha = 0.5f),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(8.dp)
                                    )
                                }
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.subtitle.ifBlank { item.rarity },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSteel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Favorite, contentDescription = "Likes", tint = PulseRed, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = item.likesCount.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SoftWhite
                                        )
                                        Spacer(modifier = Modifier.weight(1f))
                                        Text(
                                            text = item.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PulseRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- INTERACTIVE 2018-2022 TIMELINE ---
        item {
            val activeMilestone = OldEraCatalog.milestones.first { it.year == selectedYear }
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionHeader(
                    title = "Era Timeline",
                    subtitle = "Tap any year to revisit Free Fire history"
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OldEraCatalog.milestones.forEach { milestone ->
                        val isSelected = milestone.year == selectedYear
                        Surface(
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { selectedYear = milestone.year },
                            color = if (isSelected) CrimsonRed else CarbonSurface,
                            shape = CutCornerShape(6.dp),
                            border = BorderStroke(1.dp, if (isSelected) PulseRed else BorderSlate)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = milestone.year,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = ElevatedGraphite,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = activeMilestone.year,
                                style = MaterialTheme.typography.displayMedium,
                                color = PulseRed
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeMilestone.title.uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PureWhite
                                )
                                Text(
                                    text = activeMilestone.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VeteranGold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        CrimsonAccentDivider()
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = activeMilestone.highlight,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftWhite
                        )
                    }
                }
            }
        }

        // --- RECENT COMMUNITY MEMORIES PREVIEW ---
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionHeader(
                    title = "Squad Memories",
                    subtitle = "Latest throwback uploads from veterans",
                    actionLabel = "Open Feed",
                    onAction = onOpenFeed
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (recentMemories.isEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenFeed),
                        color = CarbonSurface,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, BorderSlate)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("BE THE FIRST TO POST", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Text(
                                    "Upload your favorite 2018–2022 screenshot or highlight clip.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSteel
                                )
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open feed", tint = PulseRed)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        recentMemories.forEach { post ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenFeed),
                                color = CarbonSurface,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, BorderSlate)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    ) {
                                        MediaOrFallbackImage(
                                            mediaData = post.mediaData,
                                            fallbackKey = "hero",
                                            contentDescription = post.title,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            EsportsTagBadge(text = post.eraYear)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = post.authorName,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MutedSteel,
                                                maxLines = 1
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = post.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PureWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${post.likesCount} likes · ${post.commentsCount} comments",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedSteel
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

private data class VaultTileData(
    val category: ArchiveCategory,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val imageKey: String
)

@Composable
private fun VaultCategoryTile(
    data: VaultTileData,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(92.dp)
            .clickable(onClick = onClick),
        color = CarbonSurface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, BorderSlate)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            MediaOrFallbackImage(
                mediaData = "",
                fallbackKey = data.imageKey,
                contentDescription = data.title,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(ObsidianBlack.copy(alpha = 0.92f), ObsidianBlack.copy(alpha = 0.62f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(
                    imageVector = data.icon,
                    contentDescription = data.title,
                    tint = PulseRed,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = data.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                        maxLines = 1
                    )
                    Text(
                        text = data.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftWhite.copy(alpha = 0.78f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
