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

class ArchiveRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before writing.")

    fun observeArchiveItems(asAdmin: Boolean = false): Flow<List<ArchiveItem>> {
        val query = if (asAdmin) {
            db.collection("archive_items")
        } else {
            db.collection("archive_items").whereEqualTo("status", "ACTIVE")
        }
        return query.snapshots()
            .map { snapshot ->
                snapshot.toObjects(ArchiveItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "archive_items")
                }
                throw error
            }
    }

    fun observeAnnouncements(asAdmin: Boolean = false): Flow<List<Announcement>> {
        val query = if (asAdmin) {
            db.collection("announcements")
        } else {
            db.collection("announcements").whereEqualTo("status", "ACTIVE")
        }
        return query.snapshots()
            .map { snapshot ->
                snapshot.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareByDescending<Announcement> { it.pinned }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "announcements")
                }
                throw error
            }
    }

    suspend fun saveArchiveItem(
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
        status: String = "ACTIVE"
    ): Result<Unit> {
        val path = "archive_items/${itemId ?: "new"}"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            val cleanDesc = description.trim().take(1000)
            require(cleanTitle.length >= 2) { "Title must be at least 2 characters." }
            require(cleanDesc.length >= 4) { "Description must be at least 4 characters." }
            val safeEra = if (eraYear in ERA_YEARS) eraYear else "2018"

            val docRef = if (itemId.isNullOrBlank()) {
                db.collection("archive_items").document()
            } else {
                db.collection("archive_items").document(itemId)
            }

            if (itemId.isNullOrBlank()) {
                val payload = buildMap<String, Any> {
                    put("authorId", uid)
                    put("category", category.wire)
                    put("title", cleanTitle)
                    if (subtitle.isNotBlank()) put("subtitle", subtitle.trim().take(120))
                    put("description", cleanDesc)
                    put("eraYear", safeEra)
                    if (rarity.isNotBlank()) put("rarity", rarity.trim().take(30))
                    if (statPrimary.isNotBlank()) put("statPrimary", statPrimary.trim().take(60))
                    if (statSecondary.isNotBlank()) put("statSecondary", statSecondary.trim().take(60))
                    if (externalUrl.isNotBlank()) put("externalUrl", externalUrl.trim().take(400))
                    put("imageKey", imageKey.ifBlank { "hero" }.take(60))
                    if (mediaData.isNotBlank()) put("mediaData", mediaData.take(235_000))
                    put("featured", featured)
                    put("likesCount", 0L)
                    put("status", if (status == "HIDDEN") "HIDDEN" else "ACTIVE")
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val payload = buildMap<String, Any> {
                    put("category", category.wire)
                    put("title", cleanTitle)
                    put("subtitle", subtitle.trim().take(120))
                    put("description", cleanDesc)
                    put("eraYear", safeEra)
                    put("rarity", rarity.trim().take(30))
                    put("statPrimary", statPrimary.trim().take(60))
                    put("statSecondary", statSecondary.trim().take(60))
                    put("externalUrl", externalUrl.trim().take(400))
                    put("imageKey", imageKey.ifBlank { "hero" }.take(60))
                    if (mediaData.isNotBlank()) put("mediaData", mediaData.take(235_000))
                    put("featured", featured)
                    put("status", if (status == "HIDDEN") "HIDDEN" else "ACTIVE")
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteArchiveItem(itemId: String): Result<Unit> {
        val path = "archive_items/$itemId"
        return try {
            requireUserId()
            require(itemId.isNotBlank()) { "Archive item ID required." }
            db.collection("archive_items").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleArchiveLike(itemId: String, increment: Boolean): Result<Unit> {
        val path = "archive_items/$itemId"
        return try {
            requireUserId()
            db.collection("archive_items").document(itemId).update(
                mapOf(
                    "likesCount" to FieldValue.increment(if (increment) 1L else -1L),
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

    suspend fun seedClassicCatalogToFirestore(): Result<Int> {
        return try {
            val uid = requireUserId()
            var count = 0
            for (item in OldEraCatalog.items) {
                val docRef = db.collection("archive_items").document(item.id)
                val existing = docRef.get().await()
                if (!existing.exists()) {
                    val payload = buildMap<String, Any> {
                        put("authorId", uid)
                        put("category", item.category)
                        put("title", item.title.take(80))
                        if (item.subtitle.isNotBlank()) put("subtitle", item.subtitle.take(120))
                        put("description", item.description.take(1000))
                        put("eraYear", item.eraYear)
                        if (item.rarity.isNotBlank()) put("rarity", item.rarity.take(30))
                        if (item.statPrimary.isNotBlank()) put("statPrimary", item.statPrimary.take(60))
                        if (item.statSecondary.isNotBlank()) put("statSecondary", item.statSecondary.take(60))
                        if (item.externalUrl.isNotBlank()) put("externalUrl", item.externalUrl.take(400))
                        put("imageKey", item.imageKey.take(60))
                        put("featured", item.featured)
                        put("likesCount", item.likesCount)
                        put("status", "ACTIVE")
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    docRef.set(payload).await()
                    count++
                }
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "archive_items")
            Result.failure(e)
        }
    }

    suspend fun createAnnouncement(
        title: String,
        body: String,
        tag: AnnouncementTag,
        pinned: Boolean
    ): Result<Unit> {
        val path = "announcements"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            val cleanBody = body.trim().take(500)
            require(cleanTitle.length >= 2) { "Title must be at least 2 characters." }
            require(cleanBody.length >= 4) { "Message must be at least 4 characters." }
            db.collection("announcements").document().set(
                mapOf(
                    "authorId" to uid,
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "tag" to tag.wire,
                    "status" to "ACTIVE",
                    "pinned" to pinned,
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

    suspend fun toggleAnnouncementPin(id: String, pinned: Boolean): Result<Unit> {
        val path = "announcements/$id"
        return try {
            requireUserId()
            db.collection("announcements").document(id).update(
                mapOf("pinned" to pinned, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(id: String): Result<Unit> {
        val path = "announcements/$id"
        return try {
            requireUserId()
            db.collection("announcements").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
