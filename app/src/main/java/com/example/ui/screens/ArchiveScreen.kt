package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ArchiveCategory
import com.example.data.ArchiveItem
import com.example.data.ERA_YEARS
import com.example.data.OldEraCatalog
import com.example.data.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorStatePanel
import com.example.ui.components.EsportsTagBadge
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.MediaOrFallbackImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.SelectablePill
import com.example.ui.components.esportsFieldColors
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
fun ArchiveScreen(
    selectedCategory: ArchiveCategory,
    onSelectCategory: (ArchiveCategory) -> Unit,
    archiveState: UiState<List<ArchiveItem>>,
    likedArchiveIds: Set<String>,
    onToggleLike: (ArchiveItem) -> Unit
) {
    val context = LocalContext.current
    var selectedYear by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var detailItem by remember { mutableStateOf<ArchiveItem?>(null) }

    val allItems = (archiveState as? UiState.Success)?.data ?: OldEraCatalog.items
    val filtered = remember(allItems, selectedCategory, selectedYear, searchQuery) {
        allItems.filter { item ->
            item.status == "ACTIVE" &&
                item.category == selectedCategory.wire &&
                (selectedYear == "ALL" || item.eraYear == selectedYear) &&
                (searchQuery.isBlank() ||
                    item.title.contains(searchQuery, ignoreCase = true) ||
                    item.subtitle.contains(searchQuery, ignoreCase = true) ||
                    item.description.contains(searchQuery, ignoreCase = true))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
            SectionHeader(
                title = "Old Era Vault",
                subtitle = "${filtered.size} archived items in ${selectedCategory.label}"
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Category Tabs
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ArchiveCategory.entries.forEach { cat ->
                    SelectablePill(
                        label = cat.label,
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(cat) },
                        modifier = Modifier.testTag("archive_tab_${cat.wire.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search ${selectedCategory.label.lowercase()}...", color = MutedSteel) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search", tint = PulseRed) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = MutedSteel)
                        }
                    }
                },
                singleLine = true,
                colors = esportsFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("archive_search_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Era filter pills
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (listOf("ALL") + ERA_YEARS).forEach { year ->
                    SelectablePill(
                        label = year,
                        selected = selectedYear == year,
                        onClick = { selectedYear = year }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when (archiveState) {
            is UiState.Loading -> LoadingStatePanel()
            is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStatePanel(archiveState.message) }
            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        EmptyStatePanel(
                            icon = Icons.Filled.VideoLibrary,
                            title = "No Matches Found",
                            message = "Try switching the era filter or clearing your search."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            val isLiked = item.id in likedArchiveIds
                            val displayLikes = item.likesCount + if (item.bundled && isLiked) 1L else 0L
                            ArchiveCard(
                                item = item,
                                isLiked = isLiked,
                                displayLikes = displayLikes,
                                onToggleLike = { onToggleLike(item) },
                                onClick = { detailItem = item }
                            )
                        }
                    }
                }
            }
        }
    }

    detailItem?.let { item ->
        val isLiked = item.id in likedArchiveIds
        ArchiveDetailDialog(
            item = item,
            isLiked = isLiked,
            onToggleLike = { onToggleLike(item) },
            onOpenLink = { url ->
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
            },
            onDismiss = { detailItem = null }
        )
    }
}

@Composable
private fun ArchiveCard(
    item: ArchiveItem,
    isLiked: Boolean,
    displayLikes: Long,
    onToggleLike: () -> Unit,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = CarbonSurface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, if (item.featured) CrimsonRed.copy(alpha = 0.6f) else BorderSlate)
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
                                listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.9f))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EsportsTagBadge(
                        text = item.eraYear,
                        containerColor = CrimsonRed,
                        contentColor = PureWhite,
                        borderColor = PulseRed
                    )
                    if (item.rarity.isNotBlank()) {
                        EsportsTagBadge(
                            text = item.rarity,
                            containerColor = ObsidianBlack.copy(alpha = 0.85f),
                            contentColor = VeteranGold,
                            borderColor = VeteranGold.copy(alpha = 0.55f)
                        )
                    }
                }
                if (item.category == ArchiveCategory.VIDEO.wire) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(54.dp)
                            .background(CrimsonRed.copy(alpha = 0.9f), CutCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = "Play classic clip",
                            tint = PureWhite,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.subtitle.isNotBlank()) {
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftWhite.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSteel,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (item.statPrimary.isNotBlank()) {
                            EsportsTagBadge(
                                text = item.statPrimary,
                                containerColor = ElevatedGraphite,
                                contentColor = SoftWhite,
                                borderColor = BorderSlate
                            )
                        }
                        if (item.statSecondary.isNotBlank()) {
                            EsportsTagBadge(
                                text = item.statSecondary,
                                containerColor = ElevatedGraphite,
                                contentColor = MutedSteel,
                                borderColor = BorderSlate
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable(onClick = onToggleLike)
                    ) {
                        IconButton(onClick = onToggleLike) {
                            Icon(
                                imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "Like archive item",
                                tint = if (isLiked) PulseRed else MutedSteel
                            )
                        }
                        Text(
                            text = displayLikes.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchiveDetailDialog(
    item: ArchiveItem,
    isLiked: Boolean,
    onToggleLike: () -> Unit,
    onOpenLink: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            color = CarbonSurface,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.65f))
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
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
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .background(ObsidianBlack.copy(alpha = 0.7f), CutCornerShape(6.dp))
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = PureWhite)
                    }
                }
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EsportsTagBadge(item.eraYear, CrimsonRed, PureWhite, PulseRed)
                        EsportsTagBadge(item.category)
                        if (item.rarity.isNotBlank()) {
                            EsportsTagBadge(item.rarity, CrimsonTint, VeteranGold, VeteranGold.copy(alpha = 0.5f))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(item.title, style = MaterialTheme.typography.headlineLarge, color = PureWhite)
                    if (item.subtitle.isNotBlank()) {
                        Text(item.subtitle, style = MaterialTheme.typography.titleMedium, color = VeteranGold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(item.description, style = MaterialTheme.typography.bodyLarge, color = SoftWhite)
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onToggleLike,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isLiked) PulseRed else ElevatedGraphite,
                                contentColor = PureWhite
                            ),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isLiked) "LIKED" else "LIKE")
                        }
                        if (item.externalUrl.isNotBlank()) {
                            Button(
                                onClick = { onOpenLink(item.externalUrl) },
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = PureWhite),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("WATCH CLIP")
                            }
                        }
                    }
                }
            }
        }
    }
}
