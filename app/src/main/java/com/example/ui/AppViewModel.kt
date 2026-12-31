package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ADMIN_BOOTSTRAP_EMAIL
import com.example.data.Announcement
import com.example.data.AnnouncementTag
import com.example.data.ArchiveCategory
import com.example.data.ArchiveItem
import com.example.data.ArchiveRepository
import com.example.data.ChatMessage
import com.example.data.ChatRoom
import com.example.data.CommunityRepository
import com.example.data.MediaKind
import com.example.data.MemoryComment
import com.example.data.MemoryPost
import com.example.data.ModerationReport
import com.example.data.NotificationItem
import com.example.data.OldEraCatalog
import com.example.data.UiState
import com.example.data.UserPrivateInfo
import com.example.data.UserProfile
import com.example.data.friendlyMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(
    private val archiveRepo: ArchiveRepository,
    private val communityRepo: CommunityRepository,
    val currentUserId: String,
    val userEmail: String,
    val userDisplayName: String,
    emailVerified: Boolean
) : ViewModel() {

    private val isBootstrapAdmin = emailVerified &&
        userEmail.equals(ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true)

    private val _isAdminRoster = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdminRoster
        .map { it || isBootstrapAdmin }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), isBootstrapAdmin)

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _selectedChatRoom = MutableStateFlow(ChatRoom.ALL)
    val selectedChatRoom: StateFlow<ChatRoom> = _selectedChatRoom.asStateFlow()

    private val _activeCommentMemoryId = MutableStateFlow<String?>(null)
    private val _likedMemoryIds = MutableStateFlow<Set<String>>(emptySet())
    val likedMemoryIds: StateFlow<Set<String>> = _likedMemoryIds.asStateFlow()

    private val _likedArchiveIds = MutableStateFlow<Set<String>>(emptySet())
    val likedArchiveIds: StateFlow<Set<String>> = _likedArchiveIds.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            _isAdminRoster.value = communityRepo.checkAdminRoster(currentUserId)
        }
    }

    val myProfile: StateFlow<UiState<UserProfile?>> =
        communityRepo.observeMyProfile(currentUserId)
            .toUiState("Failed to load your profile.")

    val privateInfo: StateFlow<UiState<UserPrivateInfo?>> =
        communityRepo.observePrivateInfo(currentUserId)
            .toUiState("Failed to load account preferences.")

    val archiveItems: StateFlow<UiState<List<ArchiveItem>>> =
        isAdmin.flatMapLatest { admin ->
            archiveRepo.observeArchiveItems(asAdmin = admin)
        }.map { remote ->
            val remoteIds = remote.map { it.id }.toSet()
            val merged = remote + OldEraCatalog.items.filterNot { it.id in remoteIds }
            merged.sortedWith(
                compareByDescending<ArchiveItem> { it.featured }
                    .thenBy { it.eraYear }
                    .thenBy { it.title }
            )
        }.toUiState("Failed to load Old Era archive.")

    val announcements: StateFlow<UiState<List<Announcement>>> =
        isAdmin.flatMapLatest { admin ->
            archiveRepo.observeAnnouncements(asAdmin = admin)
        }.toUiState("Failed to load announcements.")

    val memories: StateFlow<UiState<List<MemoryPost>>> =
        isAdmin.flatMapLatest { admin ->
            communityRepo.observeMemories(asAdmin = admin)
        }.toUiState("Failed to load memories feed.")

    val players: StateFlow<UiState<List<UserProfile>>> =
        isAdmin.flatMapLatest { admin ->
            communityRepo.observePlayers(asAdmin = admin)
        }.toUiState("Failed to load players directory.")

    val chatMessages: StateFlow<UiState<List<ChatMessage>>> =
        _selectedChatRoom.flatMapLatest { room ->
            communityRepo.observeChatMessages(room)
        }.toUiState("Failed to load community chat.")

    val notifications: StateFlow<UiState<List<NotificationItem>>> =
        communityRepo.observeNotifications(currentUserId)
            .toUiState("Failed to load notifications.")

    val unreadNotificationCount: StateFlow<Int> =
        notifications.map { state ->
            when (state) {
                is UiState.Success -> state.data.count { !it.read }
                else -> 0
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), 0)

    val reports: StateFlow<UiState<List<ModerationReport>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) communityRepo.observeReports() else flowOf(emptyList())
        }.toUiState("Failed to load moderation reports.")

    val activeComments: StateFlow<UiState<List<MemoryComment>>> =
        _activeCommentMemoryId.flatMapLatest { memoryId ->
            if (memoryId.isNullOrBlank()) flowOf(emptyList())
            else communityRepo.observeComments(memoryId)
        }.toUiState("Failed to load comments.")

    val dashboardCounts: StateFlow<Triple<Int, Int, Int>> =
        combine(players, memories, reports) { p, m, r ->
            val pCount = (p as? UiState.Success)?.data?.size ?: 0
            val mCount = (m as? UiState.Success)?.data?.size ?: 0
            val rCount = (r as? UiState.Success)?.data?.count { it.status == "OPEN" } ?: 0
            Triple(pCount, mCount, rCount)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), Triple(0, 0, 0))

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun selectChatRoom(room: ChatRoom) {
        _selectedChatRoom.value = room
    }

    fun setActiveCommentMemory(memoryId: String?) {
        _activeCommentMemoryId.value = memoryId
    }

    fun refreshLikedMemoryState(memoryId: String) {
        if (memoryId.isBlank() || memoryId in _likedMemoryIds.value) return
        viewModelScope.launch {
            if (communityRepo.isMemoryLikedByMe(memoryId)) {
                _likedMemoryIds.value = _likedMemoryIds.value + memoryId
            }
        }
    }

    // --- PROFILE ACTIONS ---
    fun saveProfile(
        ign: String,
        ffUid: String,
        bio: String,
        eraYear: String,
        server: String,
        favoriteMap: String,
        favoriteWeapon: String,
        rankPeak: String,
        photoData: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val current = (myProfile.value as? UiState.Success)?.data
        viewModelScope.launch {
            _isBusy.value = true
            val result = communityRepo.saveUserProfile(
                existing = current,
                ign = ign,
                ffUid = ffUid,
                bio = bio,
                eraYear = eraYear,
                server = server,
                favoriteMap = favoriteMap,
                favoriteWeapon = favoriteWeapon,
                rankPeak = rankPeak,
                photoData = photoData,
                email = userEmail
            )
            _isBusy.value = false
            result.onSuccess {
                _snackbarMessage.value = if (current == null) "Veteran profile created!" else "Profile updated!"
                onComplete(true)
            }.onFailure {
                _snackbarMessage.value = it.friendlyMessage("Could not save profile.")
                onComplete(false)
            }
        }
    }

    fun updateNotificationPrefs(notifyComments: Boolean, notifyAnnouncements: Boolean) {
        viewModelScope.launch {
            val result = communityRepo.updateNotificationPrefs(notifyComments, notifyAnnouncements, userEmail)
            result.onSuccess {
                _snackbarMessage.value = "Notification preferences saved."
            }.onFailure {
                _snackbarMessage.value = it.friendlyMessage("Could not update preferences.")
            }
        }
    }

    // --- MEMORY FEED ACTIONS ---
    fun createMemory(
        title: String,
        caption: String,
        eraYear: String,
        mediaType: MediaKind,
        mediaData: String,
        videoUrl: String,
        localVideoUri: String,
        videoDurationSec: Long,
        tagsCsv: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val profile = (myProfile.value as? UiState.Success)?.data
        val tags = tagsCsv.split(",", "#").map { it.trim() }.filter { it.isNotBlank() }.take(5)
        viewModelScope.launch {
            _isBusy.value = true
            val result = communityRepo.createMemory(
                profile = profile,
                fallbackName = userDisplayName.ifBlank { "Survivor" },
                title = title,
                caption = caption,
                eraYear = eraYear,
                mediaType = mediaType,
                mediaData = mediaData,
                videoUrl = videoUrl,
                localVideoUri = localVideoUri,
                videoDurationSec = videoDurationSec,
                tags = tags
            )
            _isBusy.value = false
            result.onSuccess {
                _snackbarMessage.value = "Memory published to the Old Era feed!"
                onComplete(true)
            }.onFailure {
                _snackbarMessage.value = it.friendlyMessage("Failed to publish memory.")
                onComplete(false)
            }
        }
    }

    fun toggleMemoryLike(memory: MemoryPost) {
        val profile = (myProfile.value as? UiState.Success)?.data
        val actor = profile?.ign?.ifBlank { userDisplayName } ?: userDisplayName.ifBlank { "Survivor" }
        viewModelScope.launch {
            val result = communityRepo.toggleMemoryLike(memory, actor)
            result.onSuccess { liked ->
                _likedMemoryIds.value = if (liked) _likedMemoryIds.value + memory.id else _likedMemoryIds.value - memory.id
            }.onFailure {
                _snackbarMessage.value = it.friendlyMessage("Failed to update like.")
            }
        }
    }

    fun addComment(memory: MemoryPost, text: String, onDone: () -> Unit = {}) {
        val profile = (myProfile.value as? UiState.Success)?.data
        viewModelScope.launch {
            val result = communityRepo.addComment(
                memory = memory,
                profile = profile,
                fallbackName = userDisplayName.ifBlank { "Survivor" },
                text = text
            )
            result.onSuccess {
                onDone()
            }.onFailure {
                _snackbarMessage.value = it.friendlyMessage("Failed to post comment.")
            }
        }
    }

    fun deleteComment(memoryId: String, commentId: String) {
        viewModelScope.launch {
            val result = communityRepo.deleteComment(memoryId, commentId)
            result.onFailure {
                _snackbarMessage.value = it.friendlyMessage("Failed to delete comment.")
            }
        }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            val result = communityRepo.deleteMemory(memoryId)
            result.onSuccess {
                _snackbarMessage.value = "Memory removed."
            }.onFailure {
                _snackbarMessage.value = it.friendlyMessage("Could not delete memory.")
            }
        }
    }

    // --- ARCHIVE ACTIONS ---
    fun toggleArchiveLike(item: ArchiveItem) {
        val wasLiked = item.id in _likedArchiveIds.value
        _likedArchiveIds.value = if (wasLiked) _likedArchiveIds.value - item.id else _likedArchiveIds.value + item.id
        if (!item.bundled) {
            viewModelScope.launch {
                val res = archiveRepo.toggleArchiveLike(item.id, increment = !wasLiked)
                res.onFailure {
                    // Revert local toggle on failure
                    _likedArchiveIds.value = if (wasLiked) _likedArchiveIds.value + item.id else _likedArchiveIds.value - item.id
                    _snackbarMessage.value = it.friendlyMessage("Could not update archive like.")
                }
            }
        }
    }

    // --- CHAT ACTIONS ---
    fun sendChatMessage(room: ChatRoom, text: String, onDone: () -> Unit = {}) {
        val profile = (myProfile.value as? UiState.Success)?.data
        viewModelScope.launch {
            val result = communityRepo.sendChatMessage(
                profile = profile,
                fallbackName = userDisplayName.ifBlank { "Survivor" },
                room = room,
                text = text
            )
            result.onSuccess { onDone() }
                .onFailure { _snackbarMessage.value = it.friendlyMessage("Failed to send message.") }
        }
    }

    fun deleteChatMessage(messageId: String) {
        viewModelScope.launch {
            val result = communityRepo.deleteChatMessage(messageId)
            result.onSuccess { _snackbarMessage.value = "Message deleted." }
                .onFailure { _snackbarMessage.value = it.friendlyMessage("Could not delete message.") }
        }
    }

    // --- NOTIFICATION ACTIONS ---
    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            communityRepo.markNotificationRead(currentUserId, id)
        }
    }

    fun markAllNotificationsRead() {
        val list = (notifications.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            communityRepo.markAllNotificationsRead(currentUserId, list)
                .onSuccess { _snackbarMessage.value = "All notifications marked read." }
                .onFailure { _snackbarMessage.value = it.friendlyMessage("Could not mark notifications.") }
        }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch {
            communityRepo.deleteNotification(currentUserId, id)
        }
    }

    // --- REPORT ACTION ---
    fun submitReport(targetType: String, targetId: String, reason: String) {
        viewModelScope.launch {
            communityRepo.submitReport(targetType, targetId, reason)
                .onSuccess { _snackbarMessage.value = "Report sent to Admin moderation queue." }
                .onFailure { _snackbarMessage.value = it.friendlyMessage("Could not submit report.") }
        }
    }

    // --- ADMIN ACTIONS ---
    fun saveArchiveItem(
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
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = archiveRepo.saveArchiveItem(
                itemId = itemId,
                category = category,
                title = title,
                subtitle = subtitle,
                description = description,
                eraYear = eraYear,
                rarity = rarity,
                statPrimary = statPrimary,
                statSecondary = statSecondary,
                externalUrl = externalUrl,
                imageKey = imageKey,
                mediaData = mediaData,
                featured = featured,
                status = status
            )
            _isBusy.value = false
            result.onSuccess {
                _snackbarMessage.value = if (itemId == null) "Archive item added!" else "Archive item updated!"
                onComplete(true)
            }.onFailure {
                _snackbarMessage.value = it.friendlyMessage("Admin save failed.")
                onComplete(false)
            }
        }
    }

    fun deleteArchiveItem(itemId: String) {
        viewModelScope.launch {
            archiveRepo.deleteArchiveItem(itemId)
                .onSuccess { _snackbarMessage.value = "Archive item deleted." }
                .onFailure { _snackbarMessage.value = it.friendlyMessage("Delete failed.") }
        }
    }

    fun seedCatalogToCloud() {
        viewModelScope.launch {
            _isBusy.value = true
            val result = archiveRepo.seedClassicCatalogToFirestore()
            _isBusy.value = false
            result.onSuccess { count ->
                _snackbarMessage.value = if (count > 0) "Synced $count classic items to Firestore!" else "All classic items are already synced."
            }.onFailure {
                _snackbarMessage.value = it.friendlyMessage("Seed sync failed.")
            }
        }
    }

    fun createAnnouncement(title: String, body: String, tag: AnnouncementTag, pinned: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = archiveRepo.createAnnouncement(title, body, tag, pinned)
            _isBusy.value = false
            result.onSuccess {
                _snackbarMessage.value = "Announcement broadcast live!"
                onDone()
            }.onFailure {
                _snackbarMessage.value = it.friendlyMessage("Could not publish announcement.")
            }
        }
    }

    fun toggleAnnouncementPin(id: String, pinned: Boolean) {
        viewModelScope.launch {
            archiveRepo.toggleAnnouncementPin(id, pinned)
                .onFailure { _snackbarMessage.value = it.friendlyMessage("Could not update pin.") }
        }
    }

    fun deleteAnnouncement(id: String) {
        viewModelScope.launch {
            archiveRepo.deleteAnnouncement(id)
                .onSuccess { _snackbarMessage.value = "Announcement deleted." }
                .onFailure { _snackbarMessage.value = it.friendlyMessage("Could not delete announcement.") }
        }
    }

    fun adminUpdateMemory(memoryId: String, featured: Boolean, status: String) {
        viewModelScope.launch {
            communityRepo.adminUpdateMemory(memoryId, featured, status)
                .onSuccess { _snackbarMessage.value = "Memory moderation updated." }
                .onFailure { _snackbarMessage.value = it.friendlyMessage("Could not update memory.") }
        }
    }

    fun adminSetPlayerFlags(targetUid: String, verified: Boolean, banned: Boolean) {
        viewModelScope.launch {
            communityRepo.adminSetPlayerFlags(targetUid, verified, banned)
                .onSuccess { _snackbarMessage.value = "Player status updated." }
                .onFailure { _snackbarMessage.value = it.friendlyMessage("Could not update player.") }
        }
    }

    fun resolveReport(reportId: String, status: String) {
        viewModelScope.launch {
            communityRepo.resolveReport(reportId, status)
                .onSuccess { _snackbarMessage.value = "Report marked $status." }
                .onFailure { _snackbarMessage.value = it.friendlyMessage("Could not update report.") }
        }
    }

    private fun <T> Flow<T>.toUiState(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).friendlyMessage(fallbackError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT),
                initialValue = UiState.Loading
            )

    private companion object {
        const val STOP_TIMEOUT = 5000L
    }
}
