package com.example.services

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.annotation.Keep
import com.example.R
import com.example.data.local.CategoryEntity
import com.example.data.local.EncryptedNoteEntity
import com.example.data.model.CryptoSpecs
import com.example.data.model.SyncStatus
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

@Keep
@IgnoreExtraProperties
data class CloudEncryptedNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val categoryId: String = "",
    val pinned: Boolean = false,
    val lockMode: String = "NONE",
    val titleCiphertext: String = "",
    val titleIv: String = "",
    val bodyCiphertext: String = "",
    val bodyIv: String = "",
    val noteSalt: String = "",
    val wordCount: Long = 0L,
    val charCount: Long = 0L,
    val checklistTotal: Long = 0L,
    val checklistDone: Long = 0L,
    val clientCreatedAt: Long = 0L,
    val clientUpdatedAt: Long = 0L,
    val versionHash: String = "",
    val archived: Boolean = false,
    val trashedAt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudCategory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val colorHex: Long = 0xFF06B6D4L,
    val defaultCategory: Boolean = false,
    val clientCreatedAt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class CloudSyncOutcome(
    val status: SyncStatus,
    val message: String,
    val syncedAt: Long = 0L,
)

/**
 * Automated zero-knowledge cloud backup powered by Firebase Firestore + Google Sign-In.
 * - Uses the provisioned named database (`R.string.firestore_database_id`), never `(default)`.
 * - Stores strictly AES-256-GCM ciphertext, IVs, salts, and non-secret metadata under `/users/{uid}/...`.
 * - Resolves conflicts deterministically via `clientUpdatedAt` timestamps (newest version wins).
 */
class CloudBackupService(
    private val context: Context,
    private val storage: StorageService,
    private val crypto: CryptoService,
    private val injectedDb: FirebaseFirestore? = null,
) {
    private fun ensureFirebaseApp(): Boolean {
        return runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            FirebaseApp.getApps(context).isNotEmpty()
        }.getOrDefault(false)
    }

    private val db: FirebaseFirestore? by lazy {
        injectedDb ?: runCatching {
            if (!ensureFirebaseApp()) return@runCatching null
            FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id),
            )
        }.getOrNull()
    }

    private val auth: FirebaseAuth? by lazy {
        runCatching {
            if (!ensureFirebaseApp()) return@runCatching null
            Firebase.auth
        }.getOrNull()
    }

    private fun requireDb(): FirebaseFirestore {
        return db ?: throw IllegalStateException("Cloud backup service is unavailable.")
    }

    private fun requireUserId(): String {
        return auth?.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Sign in with Google to enable automated cloud backup.")
    }

    fun isSignedIn(): Boolean = auth?.currentUser != null

    fun currentUserEmail(): String = auth?.currentUser?.email.orEmpty()

    fun isNetworkOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun syncVaultNow(): CloudSyncOutcome = withContext(Dispatchers.IO) {
        if (!isNetworkOnline()) {
            storage.logSyncEvent("CLOUD_BACKUP", "OFFLINE", "Offline — changes saved in encrypted local Room vault")
            return@withContext CloudSyncOutcome(SyncStatus.OFFLINE, "Offline — changes saved locally")
        }

        val uid = try {
            requireUserId()
        } catch (_: IllegalStateException) {
            return@withContext CloudSyncOutcome(SyncStatus.UNLINKED, "Sign in with Google for auto backup")
        }

        try {
            val notesPath = "users/$uid/encrypted_notes"
            val catsPath = "users/$uid/categories"
            val metaPath = "users/$uid/vault_backups/latest"

            val firestore = requireDb()
            val metaRef = firestore.collection("users").document(uid).collection("vault_backups").document("latest")
            val metaSnap = try {
                metaRef.get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.GET, metaPath)
                null
            }
            val prefs = storage.preferences.current()
            val remoteSalt = metaSnap?.getString("kdfSalt").orEmpty()
            if (
                remoteSalt.isNotBlank() &&
                remoteSalt != "uninitialized" &&
                prefs.masterSaltBase64.isNotBlank() &&
                remoteSalt != prefs.masterSaltBase64
            ) {
                storage.logSyncEvent(
                    "GOOGLE_AUTO_SYNC",
                    "ERROR",
                    "Remote backup uses a different Master Password salt — skipped merge to avoid decryption errors",
                )
                return@withContext CloudSyncOutcome(
                    SyncStatus.ERROR,
                    "Cloud backup uses a different vault key (Master Password mismatch)",
                )
            }

            // 1. Pull remote encrypted notes & categories
            val remoteNotesSnap = try {
                firestore.collection("users").document(uid).collection("encrypted_notes").get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.LIST, notesPath)
                throw e
            }

            val remoteCatsSnap = try {
                firestore.collection("users").document(uid).collection("categories").get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.LIST, catsPath)
                throw e
            }

            val remoteNotes = remoteNotesSnap.toObjects(
                CloudEncryptedNote::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ).map { it.toEntity() }

            val remoteCats = remoteCatsSnap.toObjects(
                CloudCategory::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ).map { it.toEntity() }

            // 2. Merge remote -> local (newest updatedAt wins)
            val mergeSummary = storage.mergeEncryptedRecords(remoteCats, remoteNotes)

            // 3. Push any local categories/notes newer than remote or missing remotely
            val remoteNoteMap = remoteNotes.associateBy { it.id }
            val remoteCatIds = remoteCats.map { it.id }.toSet()

            val localCats = storage.getAllCategoriesSnapshot()
            var uploadedCats = 0
            for (cat in localCats) {
                if (cat.id !in remoteCatIds) {
                    pushCategory(cat).getOrThrow()
                    uploadedCats++
                }
            }

            val localNotes = storage.getAllNotesSnapshot()
            var uploadedNotes = 0
            for (note in localNotes) {
                val remote = remoteNoteMap[note.id]
                if (remote == null || note.updatedAt > remote.updatedAt) {
                    pushNote(note, existsRemotely = remote != null).getOrThrow()
                    uploadedNotes++
                }
            }

            // 4. Update vault backup metadata snapshot
            val checksumInput = localNotes.sortedBy { it.id }
                .joinToString("|") { "${it.id}:${it.versionHash}" }
            val checksum = crypto.sha256Hex(checksumInput)
            val metaExists = metaSnap?.exists() == true

            val saltToStore = prefs.masterSaltBase64.ifBlank { "uninitialized" }
            if (metaExists) {
                metaRef.update(
                    mapOf(
                        "kdfSalt" to saltToStore,
                        "kdfIterations" to prefs.iterations,
                        "cipher" to CryptoSpecs.CIPHER_ALGORITHM,
                        "schemaVersion" to CryptoSpecs.BACKUP_SCHEMA_VERSION,
                        "noteCount" to localNotes.size,
                        "categoryCount" to localCats.size,
                        "checksum" to checksum,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                metaRef.set(
                    mapOf(
                        "userId" to uid,
                        "kdfSalt" to saltToStore,
                        "kdfIterations" to prefs.iterations,
                        "cipher" to CryptoSpecs.CIPHER_ALGORITHM,
                        "schemaVersion" to CryptoSpecs.BACKUP_SCHEMA_VERSION,
                        "noteCount" to localNotes.size,
                        "categoryCount" to localCats.size,
                        "checksum" to checksum,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }

            val now = System.currentTimeMillis()
            storage.preferences.setDriveMetadata(
                email = currentUserEmail().ifBlank { "Google Cloud Vault" },
                fileId = "firestore:vault_backups/latest",
                lastSyncedAt = now,
            )
            storage.logSyncEvent(
                "GOOGLE_AUTO_SYNC",
                "OK",
                "↑$uploadedNotes notes/$uploadedCats cats · ↓${mergeSummary.addedNotes} new/${mergeSummary.updatedNotes} updated",
            )
            CloudSyncOutcome(SyncStatus.SYNCED, "Google backup synced (encrypted)", now)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val detail = e.localizedMessage?.take(120) ?: "Cloud backup failed"
            storage.logSyncEvent("GOOGLE_AUTO_SYNC", "ERROR", detail)
            CloudSyncOutcome(SyncStatus.ERROR, detail)
        }
    }

    suspend fun pushNote(entity: EncryptedNoteEntity, existsRemotely: Boolean? = null): Result<Unit> {
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/encrypted_notes/${entity.id}"
        return try {
            val uid = requireUserId()
            val ref = requireDb().collection("users").document(uid).collection("encrypted_notes").document(entity.id)
            docPath = ref.path
            val alreadyExists = existsRemotely ?: ref.get().await().exists()
            if (alreadyExists) {
                ref.update(
                    mapOf(
                        "categoryId" to entity.categoryId,
                        "pinned" to entity.isPinned,
                        "lockMode" to entity.lockMode,
                        "titleCiphertext" to entity.titleCiphertext,
                        "titleIv" to entity.titleIv,
                        "bodyCiphertext" to entity.bodyCiphertext,
                        "bodyIv" to entity.bodyIv,
                        "noteSalt" to entity.noteSalt,
                        "wordCount" to entity.wordCount,
                        "charCount" to entity.charCount,
                        "checklistTotal" to entity.checklistTotal,
                        "checklistDone" to entity.checklistDone,
                        "clientUpdatedAt" to entity.updatedAt,
                        "versionHash" to entity.versionHash,
                        "archived" to entity.isArchived,
                        "trashedAt" to entity.trashedAt,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "categoryId" to entity.categoryId,
                        "pinned" to entity.isPinned,
                        "lockMode" to entity.lockMode,
                        "titleCiphertext" to entity.titleCiphertext,
                        "titleIv" to entity.titleIv,
                        "bodyCiphertext" to entity.bodyCiphertext,
                        "bodyIv" to entity.bodyIv,
                        "noteSalt" to entity.noteSalt,
                        "wordCount" to entity.wordCount,
                        "charCount" to entity.charCount,
                        "checklistTotal" to entity.checklistTotal,
                        "checklistDone" to entity.checklistDone,
                        "clientCreatedAt" to entity.createdAt,
                        "clientUpdatedAt" to entity.updatedAt,
                        "versionHash" to entity.versionHash,
                        "archived" to entity.isArchived,
                        "trashedAt" to entity.trashedAt,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRemoteNote(noteId: String): Result<Unit> {
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/encrypted_notes/$noteId"
        return try {
            val uid = requireUserId()
            val ref = requireDb().collection("users").document(uid).collection("encrypted_notes").document(noteId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun pushCategory(category: CategoryEntity): Result<Unit> {
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/categories/${category.id}"
        return try {
            val uid = requireUserId()
            val ref = requireDb().collection("users").document(uid).collection("categories").document(category.id)
            docPath = ref.path
            val exists = ref.get().await().exists()
            if (exists) {
                ref.update(
                    mapOf(
                        "name" to category.name.take(80),
                        "colorHex" to category.colorHex,
                        "defaultCategory" to category.isDefault,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "name" to category.name.take(80),
                        "colorHex" to category.colorHex,
                        "defaultCategory" to category.isDefault,
                        "clientCreatedAt" to category.createdAt,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRemoteCategory(categoryId: String): Result<Unit> {
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/categories/$categoryId"
        return try {
            val uid = requireUserId()
            val ref = requireDb().collection("users").document(uid).collection("categories").document(categoryId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun CloudEncryptedNote.toEntity() = EncryptedNoteEntity(
        id = id,
        categoryId = categoryId,
        isPinned = pinned,
        lockMode = lockMode,
        titleCiphertext = titleCiphertext,
        titleIv = titleIv,
        bodyCiphertext = bodyCiphertext,
        bodyIv = bodyIv,
        noteSalt = noteSalt,
        wordCount = wordCount.toInt(),
        charCount = charCount.toInt(),
        checklistTotal = checklistTotal.toInt(),
        checklistDone = checklistDone.toInt(),
        createdAt = clientCreatedAt,
        updatedAt = clientUpdatedAt,
        versionHash = versionHash,
        isArchived = archived,
        trashedAt = trashedAt,
    )

    private fun CloudCategory.toEntity() = CategoryEntity(
        id = id,
        name = name,
        colorHex = colorHex,
        isDefault = defaultCategory,
        createdAt = clientCreatedAt,
    )
}
