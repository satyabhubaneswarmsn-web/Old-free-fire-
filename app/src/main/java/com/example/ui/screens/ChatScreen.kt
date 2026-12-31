package com.example.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ChatMessage
import com.example.data.ChatRoom
import com.example.data.UiState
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
import com.example.ui.theme.CrimsonTint
import com.example.ui.theme.ElevatedGraphite
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.VeteranGold

@Composable
fun ChatScreen(
    currentUserId: String,
    isAdmin: Boolean,
    selectedRoom: ChatRoom,
    messagesState: UiState<List<ChatMessage>>,
    onSelectRoom: (ChatRoom) -> Unit,
    onSendMessage: (ChatRoom, String, () -> Unit) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onSubmitReport: (String, String, String) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    var reportingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    val listState = rememberLazyListState()

    val quickPrompts = remember {
        listOf(
            "Drop Clock Tower?",
            "Miss Old Peak!",
            "MP40 > everything",
            "Sakura or Hip Hop?"
        )
    }

    val messageList = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messageList.size) {
        if (messageList.isNotEmpty()) {
            listState.animateScrollToItem(messageList.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .imePadding()
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
            SectionHeader(
                title = "Community Chat",
                subtitle = "Live veteran lobby · ${selectedRoom.label}"
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChatRoom.entries.forEach { room ->
                    SelectablePill(
                        label = room.label,
                        selected = selectedRoom == room,
                        onClick = { onSelectRoom(room) },
                        modifier = Modifier.testTag("chat_room_${room.wire.lowercase()}")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.weight(1f)) {
            when (messagesState) {
                is UiState.Loading -> LoadingStatePanel("CONNECTING TO LOBBY...")
                is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStatePanel(messagesState.message) }
                is UiState.Success -> {
                    if (messagesState.data.isEmpty()) {
                        Box(Modifier.padding(16.dp)) {
                            EmptyStatePanel(
                                icon = Icons.Filled.Forum,
                                title = "Lobby Is Quiet",
                                message = "Drop the first message in ${selectedRoom.label} and summon the old squad!"
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(messagesState.data, key = { it.id }) { msg ->
                                val isMine = msg.userId == currentUserId
                                ChatBubble(
                                    msg = msg,
                                    isMine = isMine,
                                    canDelete = isMine || isAdmin,
                                    onDelete = { onDeleteMessage(msg.id) },
                                    onReport = { reportingMessage = msg }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Nostalgia Phrases
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickPrompts.forEach { phrase ->
                Surface(
                    color = CarbonSurface,
                    shape = CutCornerShape(6.dp),
                    border = BorderStroke(1.dp, BorderSlate),
                    onClick = { draft = phrase }
                ) {
                    Text(
                        text = phrase,
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftWhite,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Input Composer
        Surface(
            color = CarbonSurface,
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(400) },
                    placeholder = { Text("Message ${selectedRoom.label}...", color = MutedSteel) },
                    singleLine = true,
                    colors = esportsFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (draft.trim().isNotEmpty()) {
                            onSendMessage(selectedRoom, draft) { draft = "" }
                        }
                    },
                    enabled = draft.trim().isNotEmpty(),
                    modifier = Modifier
                        .background(
                            if (draft.trim().isNotEmpty()) CrimsonRed else ElevatedGraphite,
                            CutCornerShape(8.dp)
                        )
                        .testTag("chat_send_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message", tint = PureWhite)
                }
            }
        }
    }

    reportingMessage?.let { msg ->
        ReportDialog(
            targetLabel = "Message",
            onDismiss = { reportingMessage = null },
            onSubmit = { reason ->
                onSubmitReport("CHAT", msg.id, reason)
                reportingMessage = null
            }
        )
    }
}

@Composable
private fun ChatBubble(
    msg: ChatMessage,
    isMine: Boolean,
    canDelete: Boolean,
    onDelete: () -> Unit,
    onReport: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        if (!isMine) {
            PlayerAvatar(name = msg.authorName, photoData = "", modifier = Modifier.size(34.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Surface(
            color = if (isMine) CrimsonTint else CarbonSurface,
            shape = CutCornerShape(
                topStart = if (isMine) 10.dp else 2.dp,
                topEnd = if (isMine) 2.dp else 10.dp,
                bottomStart = 10.dp,
                bottomEnd = 10.dp
            ),
            border = BorderStroke(1.dp, if (isMine) CrimsonRed.copy(alpha = 0.65f) else BorderSlate),
            modifier = Modifier.fillMaxWidth(0.84f)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = msg.authorName,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isMine) VeteranGold else PureWhite,
                        maxLines = 1
                    )
                    if (msg.authorVerified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        VerifiedVeteranIcon(Modifier.size(13.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    EsportsTagBadge(
                        text = msg.authorEra,
                        containerColor = ObsidianBlack,
                        contentColor = MutedSteel,
                        borderColor = BorderSlate
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    if (canDelete) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete message", tint = MutedSteel, modifier = Modifier.size(16.dp))
                        }
                    } else {
                        IconButton(onClick = onReport) {
                            Icon(Icons.Filled.Flag, contentDescription = "Report message", tint = MutedSteel, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Text(
                    text = msg.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftWhite
                )
            }
        }
    }
}
