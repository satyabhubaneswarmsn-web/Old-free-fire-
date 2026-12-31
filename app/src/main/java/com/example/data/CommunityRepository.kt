package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CommunityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    // --- USER PROFILES & PII ---
    fun observeMyProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId).snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.GET, "users/$userId")
                }
                throw error
            }

    fun observePrivateInfo(userId: String): Flow<UserPrivateInfo?> =
        db.collection("users").document(userId).collection("private").document("info").snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(UserPrivateInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.GET, "users/$userId/private/info")
                }
                throw error
            }

    fun observePlayers(asAdmin: Boolean = false): Flow<List<UserProfile>> {
        val query = if (asAdmin) {
            db.collection("users")
        } else {
            db.collection("users").whereEqualTo("banned", false)
        }
        return query.snapshots()
            .map { snapshot ->
                snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareByDescending<UserProfile> { it.verified }
                            .thenBy { it.eraYear }
                            .thenBy { it.ign.lowercase() }
                    )
            }
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "users")
                }
                throw error
            }
    }

    suspend fun checkAdminRoster(userId: String): Boolean = try {
        db.collection("admins").document(userId).get().await().exists()
    } catch (_: Exception) {
        false
    }

    suspend fun saveUserProfile(
        existing: UserProfile?,
        ign: String,
        ffUid: String,
        bio: String,
        eraYear: String,
        server: String,
        favoriteMap: String,
        favoriteWeapon: String,
        rankPeak: String,
        photoData: String,
        email: String
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanIgn = ign.trim().take(24)
            val cleanFfUid = ffUid.trim().take(15)
            val cleanBio = bio.trim().take(240)
            require(cleanIgn.length >= 2) { "IGN must be 2–24 characters." }
            require(cleanFfUid.length >= 5) { "Free Fire UID must be 5–15 characters." }
            val safeEra = if (eraYear in ERA_YEARS) eraYear else "2018"
            val safeServer = if (server in SERVER_REGIONS) server else "IND"
            val userRef = db.collection("users").document(uid)

            if (existing == null) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("ign", cleanIgn)
                    put("ffUid", cleanFfUid)
                    if (cleanBio.isNotBlank()) put("bio", cleanBio)
                    put("eraYear", safeEra)
                    put("server", safeServer)
                    put("favoriteMap", favoriteMap.trim().ifBlank { "Bermuda" }.take(40))
                    put("favoriteWeapon", favoriteWeapon.trim().ifBlank { "MP40" }.take(40))
                    put("rankPeak", rankPeak.trim().ifBlank { "Heroic" }.take(40))
                    if (photoData.isNotBlank()) put("photoData", photoData.take(215_000))
                    put("role", "PLAYER")
                    put("verified", false)
                    put("banned", false)
                    put("postsCount", 0L)
                    put("likesReceived", 0L)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                userRef.set(payload).await()
                // Welcome notification
                createNotification(
                    recipientUid = uid,
                    actorName = "Old Era HQ",
                    type = "SYSTEM",
                    title = "Welcome, $cleanIgn!",
                    body = "NEVER FORGET THE OLD ERA. Explore 2018–2022 memories, share clips, and join the squad chat.",
                    targetId = ""
                )
            } else {
                val payload = buildMap<String, Any> {
                    put("ign", cleanIgn)
                    put("ffUid", cleanFfUid)
                    put("bio", cleanBio)
                    put("eraYear", safeEra)
                    put("server", safeServer)
                    put("favoriteMap", favoriteMap.trim().ifBlank { "Bermuda" }.take(40))
                    put("favoriteWeapon", favoriteWeapon.trim().ifBlank { "MP40" }.take(40))
                    put("rankPeak", rankPeak.trim().ifBlank { "Heroic" }.take(40))
                    if (photoData.isNotBlank()) put("photoData", photoData.take(215_000))
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                userRef.update(payload).await()
            }

            // Persist private info separately (PII isolation)
            val privateRef = userRef.collection("private").document("info")
            val privateSnap = privateRef.get().await()
            val safeEmail = email.trim().take(160)
            if (!privateSnap.exists()) {
                privateRef.set(
                    mapOf(
                        "userId" to uid,
                        "email" to safeEmail,
                        "notifyComments" to true,
                        "notifyAnnouncements" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                privateRef.update(
                    mapOf(
                        "email" to safeEmail,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateNotificationPrefs(notifyComments: Boolean, notifyAnnouncements: Boolean, email: String): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/private/info"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("private").document("info")
            val exists = ref.get().await().exists()
            if (exists) {
                ref.update(
                    mapOf(
                        "notifyComments" to notifyComments,
                        "notifyAnnouncements" to notifyAnnouncements,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "email" to email.take(160),
                        "notifyComments" to notifyComments,
                        "notifyAnnouncements" to notifyAnnouncements,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetPlayerFlags(targetUid: String, verified: Boolean, banned: Boolean): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireUserId()
            db.collection("users").document(targetUid).update(
                mapOf(
                    "verified" to verified,
                    "banned" to banned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (verified) {
                createNotification(
                    recipientUid = targetUid,
                    actorName = "Old Era Admin",
                    type = "VERIFIED",
                    title = "Verified Veteran Badge!",
                    body = "Your profile has been verified as an Old Era veteran.",
                    targetId = targetUid
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- MEMORIES FEED, LIKES & COMMENTS ---
    fun observeMemories(asAdmin: Boolean = false): Flow<List<MemoryPost>> {
        val query = if (asAdmin) {
            db.collection("memories")
        } else {
            db.collection("memories").whereEqualTo("status", "ACTIVE")
        }
        return query.snapshots()
            .map { snapshot ->
                snapshot.toObjects(MemoryPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareByDescending<MemoryPost> { it.featured }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
            }
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "memories")
                }
                throw error
            }
    }

    suspend fun createMemory(
        profile: UserProfile?,
        fallbackName: String,
        title: String,
        caption: String,
        eraYear: String,
        mediaType: MediaKind,
        mediaData: String,
        videoUrl: String,
        localVideoUri: String,
        videoDurationSec: Long,
        tags: List<String>
    ): Result<Unit> {
        val path = "memories"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            val cleanCaption = caption.trim().take(500)
            require(cleanTitle.length >= 2) { "Title must be at least 2 characters." }
            require(cleanCaption.isNotEmpty()) { "Please write a memory caption." }
            val safeEra = if (eraYear in ERA_YEARS) eraYear else "2019"
            val authorName = (profile?.ign?.ifBlank { fallbackName } ?: fallbackName).take(40).ifBlank { "Survivor" }
            val cleanTags = tags.map { it.trim().take(24) }.filter { it.isNotBlank() }.take(5)

            val docRef = db.collection("memories").document()
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("authorName", authorName)
                put("authorVerified", profile?.verified ?: false)
                put("title", cleanTitle)
                put("caption", cleanCaption)
                put("eraYear", safeEra)
                put("mediaType", mediaType.wire)
                if (mediaData.isNotBlank()) put("mediaData", mediaData.take(275_000))
                if (videoUrl.isNotBlank()) put("videoUrl", videoUrl.trim().take(400))
                if (localVideoUri.isNotBlank()) put("localVideoUri", localVideoUri.trim().take(400))
                if (videoDurationSec > 0L) put("videoDurationSec", videoDurationSec.coerceIn(0L, 3600L))
                if (cleanTags.isNotEmpty()) put("tags", cleanTags)
                put("status", "ACTIVE")
                put("featured", false)
                put("likesCount", 0L)
                put("commentsCount", 0L)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            // Best-effort bump user postsCount if profile exists
            if (profile != null) {
                runCatching {
                    db.collection("users").document(uid).update(
                        mapOf(
                            "postsCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMemoryLike(
        memory: MemoryPost,
        actorName: String
    ): Result<Boolean> {
        val path = "memories/${memory.id}"
        return try {
            val uid = requireUserId()
            val likeRef = db.collection("memories").document(memory.id).collection("likes").document(uid)
            val memRef = db.collection("memories").document(memory.id)
            val currentlyLiked = likeRef.get().await().exists()
            if (currentlyLiked) {
                likeRef.delete().await()
                memRef.update(
                    mapOf(
                        "likesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(false)
            } else {
                likeRef.set(
                    mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                memRef.update(
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (memory.userId.isNotBlank() && memory.userId != uid) {
                    runCatching {
                        createNotification(
                            recipientUid = memory.userId,
                            actorName = actorName.take(40).ifBlank { "Survivor" },
                            type = "LIKE",
                            title = "New Like on your memory",
                            body = "${actorName.ifBlank { "A survivor" }} liked \"${memory.title}\".",
                            targetId = memory.id
                        )
                    }
                }
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun isMemoryLikedByMe(memoryId: String): Boolean = try {
        val uid = auth.currentUser?.uid ?: return false
        db.collection("memories").document(memoryId).collection("likes").document(uid).get().await().exists()
    } catch (_: Exception) {
        false
    }

    fun observeComments(memoryId: String): Flow<List<MemoryComment>> =
        db.collection("memories").document(memoryId).collection("comments")
            .whereEqualTo("memoryStatus", "ACTIVE")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(MemoryComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "memories/$memoryId/comments")
                }
                throw error
            }

    suspend fun addComment(
        memory: MemoryPost,
        profile: UserProfile?,
        fallbackName: String,
        text: String
    ): Result<Unit> {
        val path = "memories/${memory.id}/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(300)
            require(cleanText.isNotEmpty()) { "Comment cannot be empty." }
            val authorName = (profile?.ign?.ifBlank { fallbackName } ?: fallbackName).take(40).ifBlank { "Survivor" }
            db.collection("memories").document(memory.id).collection("comments").document().set(
                mapOf(
                    "userId" to uid,
                    "authorName" to authorName,
                    "authorVerified" to (profile?.verified ?: false),
                    "memoryStatus" to "ACTIVE",
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("memories").document(memory.id).update(
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (memory.userId.isNotBlank() && memory.userId != uid) {
                runCatching {
                    createNotification(
                        recipientUid = memory.userId,
                        actorName = authorName,
                        type = "COMMENT",
                        title = "New comment on \"${memory.title.take(40)}\"",
                        body = "$authorName: ${cleanText.take(120)}",
                        targetId = memory.id
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(memoryId: String, commentId: String): Result<Unit> {
        val path = "memories/$memoryId/comments/$commentId"
        return try {
            requireUserId()
            db.collection("memories").document(memoryId).collection("comments").document(commentId).delete().await()
            runCatching {
                db.collection("memories").document(memoryId).update(
                    mapOf(
                        "commentsCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        val path = "memories/$memoryId"
        return try {
            requireUserId()
            db.collection("memories").document(memoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateMemory(memoryId: String, featured: Boolean, status: String): Result<Unit> {
        val path = "memories/$memoryId"
        return try {
            requireUserId()
            db.collection("memories").document(memoryId).update(
                mapOf(
                    "featured" to featured,
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- COMMUNITY CHAT ---
    fun observeChatMessages(room: ChatRoom? = null): Flow<List<ChatMessage>> {
        val base = db.collection("chat_messages").whereEqualTo("status", "ACTIVE")
        val query = if (room != null && room != ChatRoom.ALL) {
            base.whereEqualTo("room", room.wire)
        } else {
            base
        }
        return query.snapshots()
            .map { snapshot ->
                snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "chat_messages")
                }
                throw error
            }
    }

    suspend fun sendChatMessage(
        profile: UserProfile?,
        fallbackName: String,
        room: ChatRoom,
        text: String
    ): Result<Unit> {
        val path = "chat_messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(400)
            require(cleanText.isNotEmpty()) { "Message cannot be empty." }
            val authorName = (profile?.ign?.ifBlank { fallbackName } ?: fallbackName).take(40).ifBlank { "Survivor" }
            val era = profile?.eraYear?.takeIf { it in ERA_YEARS } ?: "2018"
            db.collection("chat_messages").document().set(
                mapOf(
                    "userId" to uid,
                    "authorName" to authorName,
                    "authorEra" to era,
                    "authorVerified" to (profile?.verified ?: false),
                    "room" to room.wire,
                    "text" to cleanText,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChatMessage(messageId: String): Result<Unit> {
        val path = "chat_messages/$messageId"
        return try {
            requireUserId()
            db.collection("chat_messages").document(messageId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- NOTIFICATIONS ---
    fun observeNotifications(userId: String): Flow<List<NotificationItem>> =
        db.collection("users").document(userId).collection("notifications").snapshots()
            .map { snapshot ->
                snapshot.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "users/$userId/notifications")
                }
                throw error
            }

    suspend fun createNotification(
        recipientUid: String,
        actorName: String,
        type: String,
        title: String,
        body: String,
        targetId: String
    ): Result<Unit> {
        val path = "users/$recipientUid/notifications"
        return try {
            val uid = requireUserId()
            val payload = buildMap<String, Any> {
                put("userId", recipientUid)
                put("actorUid", uid)
                put("actorName", actorName.take(40).ifBlank { "System" })
                put("type", if (type in listOf("LIKE", "COMMENT", "ANNOUNCEMENT", "VERIFIED", "SYSTEM")) type else "SYSTEM")
                put("title", title.take(80).ifBlank { "Update" })
                put("body", body.take(240).ifBlank { "Check out Free Fire Old Era." })
                if (targetId.isNotBlank()) put("targetId", targetId.take(128))
                put("read", false)
                put("createdAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(recipientUid).collection("notifications").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(userId: String, notificationId: String): Result<Unit> {
        val path = "users/$userId/notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("users").document(userId).collection("notifications").document(notificationId)
                .update(mapOf("read" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(userId: String, items: List<NotificationItem>): Result<Unit> {
        return try {
            requireUserId()
            items.filter { !it.read && it.id.isNotBlank() }.forEach { notif ->
                db.collection("users").document(userId).collection("notifications").document(notif.id)
                    .update(mapOf("read" to true)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$userId/notifications")
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(userId: String, notificationId: String): Result<Unit> {
        val path = "users/$userId/notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("users").document(userId).collection("notifications").document(notificationId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- REPORTS & MODERATION ---
    fun observeReports(): Flow<List<ModerationReport>> =
        db.collection("reports").snapshots()
            .map { snapshot ->
                snapshot.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "reports")
                }
                throw error
            }

    suspend fun submitReport(targetType: String, targetId: String, reason: String): Result<Unit> {
        val path = "reports"
        return try {
            val uid = requireUserId()
            val cleanReason = reason.trim().take(300)
            require(cleanReason.length >= 4) { "Please describe the reason (4+ chars)." }
            db.collection("reports").document().set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to if (targetType in listOf("MEMORY", "CHAT", "USER")) targetType else "MEMORY",
                    "targetId" to targetId.take(128),
                    "reason" to cleanReason,
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveReport(reportId: String, status: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            val safeStatus = if (status in listOf("RESOLVED", "DISMISSED")) status else "RESOLVED"
            db.collection("reports").document(reportId).update(
                mapOf("status" to safeStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
