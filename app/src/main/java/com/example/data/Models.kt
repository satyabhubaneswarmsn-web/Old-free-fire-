package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_BOOTSTRAP_EMAIL = "satya.bhubaneswar.msn@gmail.com"
const val APP_TAGLINE = "NEVER FORGET THE OLD ERA"

val ERA_YEARS = listOf("2018", "2019", "2020", "2021", "2022")
val SERVER_REGIONS = listOf("IND", "BD", "ID", "BR", "SG", "TH", "EU", "NA", "OTHER")
val CLASSIC_MAPS = listOf("Bermuda", "Purgatory", "Kalahari", "Bermuda Remastered", "Alpine")
val CLASSIC_WEAPONS = listOf("MP40", "M1887", "AWM", "M1014", "AK47", "SCAR", "Groza", "Desert Eagle", "UMP", "M14")
val RANK_OPTIONS = listOf("Heroic S1", "Heroic S2-S10", "Heroic", "Grandmaster", "Diamond", "Platinum", "Gold", "Veteran")

enum class ArchiveCategory(val wire: String, val label: String) {
    PLAYER("PLAYER", "Old Players"),
    BUNDLE("BUNDLE", "Old Bundles"),
    MAP("MAP", "Old Maps"),
    WEAPON("WEAPON", "Old Weapons"),
    EVENT("EVENT", "Old Events"),
    VIDEO("VIDEO", "Old Videos");

    companion object {
        fun fromWire(value: String): ArchiveCategory =
            entries.firstOrNull { it.wire == value } ?: BUNDLE
    }
}

enum class MediaKind(val wire: String, val label: String) {
    PHOTO("PHOTO", "Photo"),
    VIDEO("VIDEO", "Video"),
    TEXT("TEXT", "Story");

    companion object {
        fun fromWire(value: String): MediaKind =
            entries.firstOrNull { it.wire == value } ?: TEXT
    }
}

enum class ChatRoom(val wire: String, val label: String) {
    ALL("ALL", "Global"),
    OLD_ERA("OLD_ERA", "2018–2020"),
    RANK_SQUAD("RANK_SQUAD", "Squad Up"),
    MEMORIES("MEMORIES", "Memories");

    companion object {
        fun fromWire(value: String): ChatRoom =
            entries.firstOrNull { it.wire == value } ?: ALL
    }
}

enum class AnnouncementTag(val wire: String, val label: String) {
    EVENT("EVENT", "Event"),
    ARCHIVE("ARCHIVE", "Archive"),
    COMMUNITY("COMMUNITY", "Community"),
    ALERT("ALERT", "Alert");

    companion object {
        fun fromWire(value: String): AnnouncementTag =
            entries.firstOrNull { it.wire == value } ?: COMMUNITY
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ign: String = "",
    val ffUid: String = "",
    val bio: String = "",
    val eraYear: String = "2018",
    val server: String = "IND",
    val favoriteMap: String = "Bermuda",
    val favoriteWeapon: String = "MP40",
    val rankPeak: String = "Heroic",
    val photoData: String = "",
    val role: String = "PLAYER",
    val verified: Boolean = false,
    val banned: Boolean = false,
    val postsCount: Long = 0L,
    val likesReceived: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPrivateInfo(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val notifyComments: Boolean = true,
    val notifyAnnouncements: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val type: String = "SYSTEM",
    val title: String = "",
    val body: String = "",
    val targetId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ArchiveItem(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val category: String = "BUNDLE",
    val title: String = "",
    val subtitle: String = "",
    val description: String = "",
    val eraYear: String = "2018",
    val rarity: String = "LEGENDARY",
    val statPrimary: String = "",
    val statSecondary: String = "",
    val externalUrl: String = "",
    val imageKey: String = "hero",
    val mediaData: String = "",
    val featured: Boolean = false,
    val likesCount: Long = 0L,
    val status: String = "ACTIVE",
    val bundled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MemoryPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorVerified: Boolean = false,
    val title: String = "",
    val caption: String = "",
    val eraYear: String = "2019",
    val mediaType: String = "TEXT",
    val mediaData: String = "",
    val videoUrl: String = "",
    val localVideoUri: String = "",
    val videoDurationSec: Long = 0L,
    val tags: List<String> = emptyList(),
    val status: String = "ACTIVE",
    val featured: Boolean = false,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MemoryComment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorVerified: Boolean = false,
    val memoryStatus: String = "ACTIVE",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorEra: String = "2018",
    val authorVerified: Boolean = false,
    val room: String = "ALL",
    val text: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val title: String = "",
    val body: String = "",
    val tag: String = "COMMUNITY",
    val status: String = "ACTIVE",
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "MEMORY",
    val targetId: String = "",
    val reason: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
