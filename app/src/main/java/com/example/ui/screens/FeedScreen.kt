package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ERA_YEARS
import com.example.data.MediaKind
import com.example.data.MediaUtils
import com.example.data.MemoryComment
import com.example.data.MemoryPost
import com.example.data.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorStatePanel
import com.example.ui.components.EsportsTagBadge
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.LocalVideoPlayerDialog
import com.example.ui.components.MediaOrFallbackImage
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.ReportDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.SelectablePill
import com.example.ui.components.VerifiedVeteranIcon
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
import kotlinx.coroutines.launch

@Composable
fun FeedScreen(
    currentUserId: String,
    isAdmin: Boolean,
    isBusy: Boolean,
    memoriesState: UiState<List<MemoryPost>>,
    likedMemoryIds: Set<String>,
    activeCommentsState: UiState<List<MemoryComment>>,
    onRefreshLike: (String) -> Unit,
    onToggleLike: (MemoryPost) -> Unit,
    onOpenComments: (String?) -> Unit,
    onAddComment: (MemoryPost, String, () -> Unit) -> Unit,
    onDeleteComment: (String, String) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onCreateMemory: (
        title: String,
        caption: String,
        eraYear: String,
        mediaType: MediaKind,
        mediaData: String,
        videoUrl: String,
        localVideoUri: String,
        videoDurationSec: Long,
        tagsCsv: String,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onSubmitReport: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    var showComposer by remember { mutableStateOf(false) }
    var eraFilter by remember { mutableStateOf("ALL") }
    var mediaFilter by remember { mutableStateOf("ALL") }
    var activeCommentMemory by remember { mutableStateOf<MemoryPost?>(null) }
    var playingVideo by remember { mutableStateOf<Pair<String, String>?>(null) }
    var reportingMemory by remember { mutableStateOf<MemoryPost?>(null) }

    Scaffold(
        containerColor = ObsidianBlack,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showComposer = true },
                containerColor = CrimsonRed,
                contentColor = PureWhite,
                shape = CutCornerShape(12.dp),
                modifier = Modifier.testTag("feed_upload_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Upload photo or video memory")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                SectionHeader(
                    title = "Memories Feed",
                    subtitle = "Upload classic screenshots, clips & stories"
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("ALL", "PHOTO", "VIDEO", "TEXT").forEach { kind ->
                        SelectablePill(
                            label = if (kind == "ALL") "ALL TYPES" else kind,
                            selected = mediaFilter == kind,
                            onClick = { mediaFilter = kind }
                        )
                    }
                    ERA_YEARS.forEach { year ->
                        SelectablePill(
                            label = year,
                            selected = eraFilter == year,
                            onClick = { eraFilter = if (eraFilter == year) "ALL" else year }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            when (memoriesState) {
                is UiState.Loading -> LoadingStatePanel("LOADING MEMORIES...")
                is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStatePanel(memoriesState.message) }
                is UiState.Success -> {
                    val items = memoriesState.data.filter { post ->
                        (isAdmin || post.status == "ACTIVE") &&
                            (eraFilter == "ALL" || post.eraYear == eraFilter) &&
                            (mediaFilter == "ALL" || post.mediaType == mediaFilter)
                    }
                    if (items.isEmpty()) {
                        Box(Modifier.padding(16.dp)) {
                            EmptyStatePanel(
                                icon = Icons.Filled.PhotoLibrary,
                                title = "No Memories Yet",
                                message = "Tap + to upload your first 2018–2022 screenshot, video highlight, or squad story.",
                                actionLabel = "Upload Memory",
                                onAction = { showComposer = true }
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(items, key = { it.id }) { post ->
                                LaunchedEffect(post.id) { onRefreshLike(post.id) }
                                MemoryCard(
                                    post = post,
                                    isLiked = post.id in likedMemoryIds,
                                    canDelete = isAdmin || post.userId == currentUserId,
                                    onLike = { onToggleLike(post) },
                                    onComment = {
                                        activeCommentMemory = post
                                        onOpenComments(post.id)
                                    },
                                    onDelete = { onDeleteMemory(post.id) },
                                    onReport = { reportingMemory = post },
                                    onPlayLocalVideo = { uri ->
                                        playingVideo = post.title to uri
                                    },
                                    onOpenExternalVideo = { url ->
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showComposer) {
        UploadMemoryDialog(
            isBusy = isBusy,
            onDismiss = { showComposer = false },
            onPublish = { title, caption, eraYear, kind, mediaData, videoUrl, localUri, durationSec, tags ->
                onCreateMemory(title, caption, eraYear, kind, mediaData, videoUrl, localUri, durationSec, tags) { ok ->
                    if (ok) showComposer = false
                }
            }
        )
    }

    activeCommentMemory?.let { memory ->
        CommentsDialog(
            memory = memory,
            currentUserId = currentUserId,
            isAdmin = isAdmin,
            commentsState = activeCommentsState,
            onAddComment = { text, done -> onAddComment(memory, text, done) },
            onDeleteComment = { cid -> onDeleteComment(memory.id, cid) },
            onDismiss = {
                activeCommentMemory = null
                onOpenComments(null)
            }
        )
    }

    playingVideo?.let { (title, uri) ->
        LocalVideoPlayerDialog(
            title = title,
            videoUri = uri,
            onDismiss = { playingVideo = null }
        )
    }

    reportingMemory?.let { memory ->
        ReportDialog(
            targetLabel = "Memory",
            onDismiss = { reportingMemory = null },
            onSubmit = { reason ->
                onSubmitReport("MEMORY", memory.id, reason)
                reportingMemory = null
            }
        )
    }
}

@Composable
private fun MemoryCard(
    post: MemoryPost,
    isLiked: Boolean,
    canDelete: Boolean,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit,
    onPlayLocalVideo: (String) -> Unit,
    onOpenExternalVideo: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = CarbonSurface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, if (post.featured) VeteranGold.copy(alpha = 0.6f) else BorderSlate)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerAvatar(name = post.authorName, photoData = "", modifier = Modifier.size(40.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = post.authorName,
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (post.authorVerified) {
                            Spacer(modifier = Modifier.width(4.dp))
                            VerifiedVeteranIcon(Modifier.size(14.dp))
                        }
                        if (post.featured) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.Filled.PushPin, contentDescription = "Featured", tint = VeteranGold, modifier = Modifier.size(14.dp))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EsportsTagBadge(text = post.eraYear)
                        EsportsTagBadge(
                            text = post.mediaType,
                            containerColor = ElevatedGraphite,
                            contentColor = SoftWhite,
                            borderColor = BorderSlate
                        )
                    }
                }
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete memory", tint = MutedSteel)
                    }
                } else {
                    IconButton(onClick = onReport) {
                        Icon(Icons.Filled.Flag, contentDescription = "Report memory", tint = MutedSteel)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(post.title, style = MaterialTheme.typography.titleLarge, color = PureWhite)
            Spacer(modifier = Modifier.height(4.dp))
            Text(post.caption, style = MaterialTheme.typography.bodyMedium, color = SoftWhite)

            if (post.mediaType != MediaKind.TEXT.wire || post.mediaData.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(Color.Black, MaterialTheme.shapes.small)
                        .clickable(enabled = post.mediaType == MediaKind.VIDEO.wire) {
                            when {
                                post.localVideoUri.isNotBlank() -> onPlayLocalVideo(post.localVideoUri)
                                post.videoUrl.isNotBlank() -> onOpenExternalVideo(post.videoUrl)
                            }
                        }
                ) {
                    MediaOrFallbackImage(
                        mediaData = post.mediaData,
                        fallbackKey = if (post.mediaType == MediaKind.VIDEO.wire) "weapons" else "map",
                        contentDescription = post.title,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (post.mediaType == MediaKind.VIDEO.wire) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(54.dp)
                                .background(CrimsonRed.copy(alpha = 0.9f), CutCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play video", tint = PureWhite, modifier = Modifier.size(30.dp))
                        }
                        EsportsTagBadge(
                            text = MediaUtils.formatDuration(post.videoDurationSec),
                            containerColor = ObsidianBlack.copy(alpha = 0.85f),
                            contentColor = PureWhite,
                            borderColor = BorderSlate,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                        )
                    }
                }
            }

            if (post.videoUrl.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { onOpenExternalVideo(post.videoUrl) },
                    border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.5f)),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = PulseRed, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("OPEN VIDEO LINK", color = PulseRed, style = MaterialTheme.typography.labelLarge)
                }
            }

            if (post.tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    post.tags.forEach { tag ->
                        EsportsTagBadge(
                            text = "#$tag",
                            containerColor = ElevatedGraphite,
                            contentColor = MutedSteel,
                            borderColor = BorderSlate
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(onClick = onLike)
                ) {
                    IconButton(onClick = onLike) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Like memory",
                            tint = if (isLiked) PulseRed else MutedSteel
                        )
                    }
                    Text(post.likesCount.toString(), style = MaterialTheme.typography.titleMedium, color = PureWhite)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(onClick = onComment)
                ) {
                    IconButton(onClick = onComment) {
                        Icon(
                            imageVector = Icons.Filled.ChatBubbleOutline,
                            contentDescription = "Comments",
                            tint = MutedSteel
                        )
                    }
                    Text(post.commentsCount.toString(), style = MaterialTheme.typography.titleMedium, color = PureWhite)
                }
            }
        }
    }
}

@Composable
private fun UploadMemoryDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onPublish: (
        title: String,
        caption: String,
        eraYear: String,
        mediaType: MediaKind,
        mediaData: String,
        videoUrl: String,
        localVideoUri: String,
        videoDurationSec: Long,
        tagsCsv: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var eraYear by remember { mutableStateOf("2019") }
    var mediaKind by remember { mutableStateOf(MediaKind.PHOTO) }
    var mediaData by remember { mutableStateOf("") }
    var videoUrl by remember { mutableStateOf("") }
    var localVideoUri by remember { mutableStateOf("") }
    var videoDuration by remember { mutableStateOf(0L) }
    var tagsCsv by remember { mutableStateOf("bermuda, oldera") }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var processingMedia by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            processingMedia = true
            statusNote = "Compressing photo for fast community sync..."
            scope.launch {
                MediaUtils.encodeImageUriToDataUri(context, uri, isAvatar = false)
                    .onSuccess {
                        mediaData = it
                        localVideoUri = ""
                        videoDuration = 0L
                        mediaKind = MediaKind.PHOTO
                        statusNote = "Photo ready to upload!"
                    }
                    .onFailure { statusNote = "Failed to process selected photo." }
                processingMedia = false
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            processingMedia = true
            statusNote = "Extracting video preview frame..."
            scope.launch {
                MediaUtils.extractVideoMeta(context, uri)
                    .onSuccess { meta ->
                        mediaData = meta.thumbnailDataUri
                        localVideoUri = meta.localUri
                        videoDuration = meta.durationSec
                        mediaKind = MediaKind.VIDEO
                        statusNote = "Video attached (${MediaUtils.formatDuration(meta.durationSec)}). Add an optional cloud link so everyone can watch the full clip."
                    }
                    .onFailure { statusNote = "Could not read video metadata." }
                processingMedia = false
            }
        }
    }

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
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("UPLOAD MEMORY", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = PureWhite)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MediaKind.entries.forEach { kind ->
                        SelectablePill(
                            label = kind.label,
                            selected = mediaKind == kind,
                            onClick = { mediaKind = kind }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        border = BorderStroke(1.dp, CrimsonRed),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f).testTag("pick_photo_btn")
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = PulseRed, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PHOTO", color = PureWhite, style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        border = BorderStroke(1.dp, CrimsonRed),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f).testTag("pick_video_btn")
                    ) {
                        Icon(Icons.Filled.VideoCall, contentDescription = null, tint = PulseRed, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("VIDEO", color = PureWhite, style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (!statusNote.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(color = CrimsonTint.copy(alpha = 0.5f), shape = MaterialTheme.shapes.small) {
                        Text(
                            text = statusNote.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftWhite,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (mediaData.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    ) {
                        MediaOrFallbackImage(
                            mediaData = mediaData,
                            fallbackKey = "hero",
                            contentDescription = "Selected media preview",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text("Memory Title *") },
                    singleLine = true,
                    colors = esportsFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("memory_title_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(500) },
                    label = { Text("Tell the story behind this memory *") },
                    colors = esportsFieldColors(),
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("memory_caption_input")
                )

                if (mediaKind == MediaKind.VIDEO) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = videoUrl,
                        onValueChange = { videoUrl = it.take(400) },
                        label = { Text("Optional Video Clip Link (YouTube / Drive)") },
                        singleLine = true,
                        colors = esportsFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Tip: Video thumbnails sync to everyone instantly. Full cloud video hosting requires enabling Firebase Storage in the Firebase Console.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSteel,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = tagsCsv,
                    onValueChange = { tagsCsv = it.take(80) },
                    label = { Text("Tags (comma separated)") },
                    singleLine = true,
                    colors = esportsFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text("ERA YEAR", style = MaterialTheme.typography.labelMedium, color = MutedSteel)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ERA_YEARS.forEach { year ->
                        SelectablePill(year, selected = eraYear == year, onClick = { eraYear = year })
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = {
                        onPublish(title, caption, eraYear, mediaKind, mediaData, videoUrl, localVideoUri, videoDuration, tagsCsv)
                    },
                    enabled = !isBusy && !processingMedia && title.trim().length >= 2 && caption.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = PureWhite),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("publish_memory_btn")
                ) {
                    if (isBusy || processingMedia) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                    } else {
                        Text("PUBLISH MEMORY", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentsDialog(
    memory: MemoryPost,
    currentUserId: String,
    isAdmin: Boolean,
    commentsState: UiState<List<MemoryComment>>,
    onAddComment: (String, () -> Unit) -> Unit,
    onDeleteComment: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf("") }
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
            border = BorderStroke(1.dp, BorderSlate)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("COMMENTS", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                        Text(memory.title, style = MaterialTheme.typography.bodySmall, color = MutedSteel, maxLines = 1)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close comments", tint = PureWhite)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Box(modifier = Modifier.height(260.dp)) {
                    when (commentsState) {
                        is UiState.Loading -> LoadingStatePanel("LOADING COMMENTS...")
                        is UiState.Error -> ErrorStatePanel(commentsState.message)
                        is UiState.Success -> {
                            if (commentsState.data.isEmpty()) {
                                EmptyStatePanel(
                                    icon = Icons.Filled.ChatBubbleOutline,
                                    title = "No Comments Yet",
                                    message = "Start the conversation about this Old Era memory."
                                )
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(commentsState.data, key = { it.id }) { comment ->
                                        Surface(
                                            color = ElevatedGraphite,
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                PlayerAvatar(name = comment.authorName, photoData = "", modifier = Modifier.size(32.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(comment.authorName, style = MaterialTheme.typography.labelLarge, color = PureWhite)
                                                        if (comment.authorVerified) {
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            VerifiedVeteranIcon(Modifier.size(12.dp))
                                                        }
                                                    }
                                                    Text(comment.text, style = MaterialTheme.typography.bodyMedium, color = SoftWhite)
                                                }
                                                if (isAdmin || comment.userId == currentUserId) {
                                                    IconButton(onClick = { onDeleteComment(comment.id) }) {
                                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete comment", tint = MutedSteel, modifier = Modifier.size(18.dp))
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

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it.take(300) },
                        placeholder = { Text("Write a comment...", color = MutedSteel) },
                        singleLine = true,
                        colors = esportsFieldColors(),
                        modifier = Modifier.weight(1f).testTag("comment_input")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (text.trim().isNotEmpty()) {
                                onAddComment(text) { text = "" }
                            }
                        },
                        enabled = text.trim().isNotEmpty(),
                        modifier = Modifier
                            .background(CrimsonRed, CutCornerShape(8.dp))
                            .testTag("send_comment_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send comment", tint = PureWhite)
                    }
                }
            }
        }
    }
}
