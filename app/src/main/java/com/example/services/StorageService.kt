package com.example.services

import com.example.data.local.CategoryEntity
import com.example.data.local.EncryptedNoteEntity
import com.example.data.local.SyncLogEntity
import com.example.data.local.VaultDao
import com.example.data.local.VaultPreferences
import com.example.data.local.VaultPrefsState
import com.example.data.model.AutoLockOption
import com.example.data.model.BackupMergeSummary
import com.example.data.model.CategoryItem
import com.example.data.model.CryptoSpecs
import com.example.data.model.DecryptedNote
import com.example.data.model.FilterKeys
import com.example.data.model.NoteEnvelopeCodec
import com.example.data.model.NoteImageAttachment
import com.example.data.model.NoteLockMode
import com.example.data.model.NoteLockTimeout
import com.example.data.model.NoteReminderConfig
import com.example.data.model.NoteSummary
import com.example.data.model.SyncLogItem
import com.example.data.model.ViewMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException
import java.util.UUID

/**
 * Local-first encrypted storage repository powered by Room + DataStore + CryptoService.
 * All note titles and bodies are encrypted with AES-256-GCM before persisting.
 */
class StorageService(
    private val dao: VaultDao,
    val preferences: VaultPreferences,
    val crypto: CryptoService,
) {
    val prefsFlow: Flow<VaultPrefsState> = preferences.stateFlow

    val categoriesFlow: Flow<List<CategoryItem>> = dao.observeAllCategories().map { list ->
        list.map {
            CategoryItem(
                id = it.id,
                name = it.name,
                colorHex = it.colorHex,
                isDefault = it.isDefault,
                createdAt = it.createdAt,
            )
        }
    }

    val encryptedNotesFlow: Flow<List<EncryptedNoteEntity>> = dao.observeAllNotes()

    val syncLogsFlow: Flow<List<SyncLogItem>> = dao.observeSyncLogs().map { list ->
        list.map {
            SyncLogItem(
                id = it.id,
                timestamp = it.timestamp,
                action = it.action,
                status = it.status,
                detail = it.detail,
            )
        }
    }

    suspend fun initializeNewVault(masterPassword: String): ByteArray = withContext(Dispatchers.Default) {
        val salt = crypto.generateSaltBase64()
        val (verifier, keyBytes) = crypto.initializeSession(
            masterPassword = masterPassword,
            saltBase64 = salt,
            iterations = CryptoSpecs.PBKDF2_ITERATIONS,
        )
        preferences.saveMasterCredentials(salt, verifier, CryptoSpecs.PBKDF2_ITERATIONS)
        seedDefaultCategories()
        logSyncEvent("VAULT_INIT", "OK", "Initialized AES-256-GCM vault (${CryptoSpecs.PBKDF2_ITERATIONS} PBKDF2 rounds)")
        keyBytes
    }

    suspend fun unlockVault(masterPassword: String): Boolean = withContext(Dispatchers.Default) {
        val prefs = preferences.current()
        if (!prefs.isVaultInitialized) return@withContext false
        val ok = crypto.verifyAndUnlock(
            masterPassword = masterPassword,
            saltBase64 = prefs.masterSaltBase64,
            expectedVerifierBase64 = prefs.masterVerifierBase64,
            iterations = prefs.iterations,
        )
        if (ok) {
            seedDefaultCategories()
        }
        ok
    }

    suspend fun verifyMasterPassword(masterPassword: String): Boolean = withContext(Dispatchers.Default) {
        val prefs = preferences.current()
        if (!prefs.isVaultInitialized) return@withContext false
        crypto.verifyPassphraseOnly(
            passphrase = masterPassword,
            saltBase64 = prefs.masterSaltBase64,
            expectedVerifierBase64 = prefs.masterVerifierBase64,
            iterations = prefs.iterations,
        )
    }

    fun lockVault() {
        crypto.lockAndPurge()
    }

    suspend fun seedDefaultCategories() {
        val existing = dao.getAllCategoriesSnapshot()
        if (existing.isNotEmpty()) return
        val now = System.currentTimeMillis()
        val defaults = listOf(
            CategoryEntity("cat_personal", "Personal", 0xFF06B6D4L, isDefault = true, createdAt = now),
            CategoryEntity("cat_trading", "Trading", 0xFF10B981L, isDefault = true, createdAt = now + 1),
            CategoryEntity("cat_credentials", "Credentials", 0xFF8B5CF6L, isDefault = true, createdAt = now + 2),
            CategoryEntity("cat_work", "Work", 0xFFF59E0BL, isDefault = true, createdAt = now + 3),
        )
        dao.upsertCategories(defaults)
    }

    fun buildSummary(entity: EncryptedNoteEntity): NoteSummary {
        val mode = NoteLockMode.entries.firstOrNull { it.name == entity.lockMode } ?: NoteLockMode.NONE
        val isLockedNote = mode != NoteLockMode.NONE

        val titleText = if (mode == NoteLockMode.CUSTOM_PIN) {
            runCatching { crypto.decryptWithMasterKey(entity.titleCiphertext, entity.titleIv) }
                .getOrElse { "Encrypted Entry" }
        } else {
            runCatching { crypto.decryptWithMasterKey(entity.titleCiphertext, entity.titleIv) }
                .getOrElse { "Locked Note" }
        }

        val unpacked = if (isLockedNote) {
            null
        } else {
            runCatching {
                val rawBody = crypto.decryptWithMasterKey(entity.bodyCiphertext, entity.bodyIv)
                NoteEnvelopeCodec.unpack(rawBody)
            }.getOrNull()
        }

        val preview = when {
            isLockedNote -> {
                val hashSlice = entity.versionHash.take(24).uppercase()
                "AES256::$hashSlice…"
            }
            unpacked != null -> {
                unpacked.textBody.replace(Regex("[#*`>\\[\\]]"), "").trim().take(180)
            }
            else -> "Decryption unavailable"
        }

        return NoteSummary(
            id = entity.id,
            title = if (mode == NoteLockMode.CUSTOM_PIN && !crypto.isUnlocked()) "Protected Entry" else titleText,
            preview = preview,
            categoryId = entity.categoryId,
            isPinned = entity.isPinned,
            lockMode = mode,
            updatedAt = entity.updatedAt,
            createdAt = entity.createdAt,
            ivPreview = crypto.shortIvTag(entity.bodyIv),
            versionHash = entity.versionHash,
            wordCount = entity.wordCount,
            charCount = entity.charCount,
            checklistTotal = entity.checklistTotal,
            checklistDone = entity.checklistDone,
            isTitleMasked = isLockedNote,
            imageCount = unpacked?.images?.size ?: 0,
            reminder = unpacked?.reminder,
            isArchived = entity.isArchived,
            trashedAt = entity.trashedAt,
        )
    }

    suspend fun decryptNote(noteId: String, customPin: String? = null): Result<DecryptedNote> =
        withContext(Dispatchers.Default) {
            runCatching {
                val entity = dao.getNoteById(noteId) ?: error("Note not found")
                val mode = NoteLockMode.entries.firstOrNull { it.name == entity.lockMode } ?: NoteLockMode.NONE
                val title = try {
                    crypto.decryptWithMasterKey(entity.titleCiphertext, entity.titleIv)
                } catch (_: GeneralSecurityException) {
                    error("Unable to decrypt note title with the current vault key.")
                }
                val body = when (mode) {
                    NoteLockMode.CUSTOM_PIN -> {
                        val pin = customPin?.takeIf { it.isNotBlank() }
                            ?: error("Dedicated PIN required")
                        try {
                            crypto.decryptWithCustomPin(
                                ciphertextBase64 = entity.bodyCiphertext,
                                ivBase64 = entity.bodyIv,
                                pin = pin,
                                noteSaltBase64 = entity.noteSalt,
                            )
                        } catch (_: GeneralSecurityException) {
                            error("Incorrect note PIN — decryption failed.")
                        }
                    }
                    else -> try {
                        crypto.decryptWithMasterKey(entity.bodyCiphertext, entity.bodyIv)
                    } catch (_: GeneralSecurityException) {
                        error("Unable to decrypt note with the current vault key.")
                    }
                }
                val unpacked = NoteEnvelopeCodec.unpack(body)
                DecryptedNote(
                    id = entity.id,
                    title = title,
                    body = unpacked.textBody,
                    categoryId = entity.categoryId,
                    isPinned = entity.isPinned,
                    lockMode = mode,
                    createdAt = entity.createdAt,
                    updatedAt = entity.updatedAt,
                    ivBase64 = entity.bodyIv,
                    versionHash = entity.versionHash,
                    images = unpacked.images,
                    reminder = unpacked.reminder,
                    isArchived = entity.isArchived,
                    trashedAt = entity.trashedAt,
                )
            }
        }

    /**
     * Automatically detects and re-encrypts any note affected by the prior first-session
     * key-aliasing bug (where the in-memory key was zeroed right after vault creation).
     * Never modifies notes that decrypt with the real key or belong to a different vault.
     */
    suspend fun repairZeroKeyEncryptedNotesIfNeeded(): Int = withContext(Dispatchers.Default) {
        if (!crypto.isUnlocked()) return@withContext 0
        val allNotes = dao.getAllNotesSnapshot()
        var repaired = 0
        val toUpdate = mutableListOf<EncryptedNoteEntity>()
        val now = System.currentTimeMillis()

        for (entity in allNotes) {
            val mode = NoteLockMode.entries.firstOrNull { it.name == entity.lockMode } ?: NoteLockMode.NONE
            var changed = false
            var titleCiphertext = entity.titleCiphertext
            var titleIv = entity.titleIv
            var bodyCiphertext = entity.bodyCiphertext
            var bodyIv = entity.bodyIv

            val titleMatchesCurrentKey = runCatching {
                crypto.decryptWithMasterKey(entity.titleCiphertext, entity.titleIv)
            }.isSuccess
            if (!titleMatchesCurrentKey) {
                val legacyTitle = crypto.decryptWithLegacyZeroKey(entity.titleCiphertext, entity.titleIv)
                if (legacyTitle != null) {
                    val reEncryptedTitle = crypto.encryptWithMasterKey(legacyTitle)
                    titleCiphertext = reEncryptedTitle.ciphertextBase64
                    titleIv = reEncryptedTitle.ivBase64
                    changed = true
                }
            }

            if (mode != NoteLockMode.CUSTOM_PIN) {
                val bodyMatchesCurrentKey = runCatching {
                    crypto.decryptWithMasterKey(entity.bodyCiphertext, entity.bodyIv)
                }.isSuccess
                if (!bodyMatchesCurrentKey) {
                    val legacyBody = crypto.decryptWithLegacyZeroKey(entity.bodyCiphertext, entity.bodyIv)
                    if (legacyBody != null) {
                        val reEncryptedBody = crypto.encryptWithMasterKey(legacyBody)
                        bodyCiphertext = reEncryptedBody.ciphertextBase64
                        bodyIv = reEncryptedBody.ivBase64
                        changed = true
                    }
                }
            }

            if (changed) {
                val versionHash = crypto.sha256Hex("${entity.id}:$now:$bodyCiphertext:$titleCiphertext")
                toUpdate += entity.copy(
                    titleCiphertext = titleCiphertext,
                    titleIv = titleIv,
                    bodyCiphertext = bodyCiphertext,
                    bodyIv = bodyIv,
                    updatedAt = now,
                    versionHash = versionHash,
                )
                repaired++
            }
        }

        if (toUpdate.isNotEmpty()) {
            dao.upsertNotes(toUpdate)
            logSyncEvent(
                "KEY_REPAIR",
                "OK",
                "Recovered & re-encrypted $repaired note(s) with verified master key",
            )
        }
        repaired
    }

    suspend fun saveNote(
        id: String?,
        title: String,
        body: String,
        categoryId: String,
        isPinned: Boolean,
        lockMode: NoteLockMode,
        customPin: String?,
        existingCreatedAt: Long? = null,
        images: List<NoteImageAttachment> = emptyList(),
        reminder: NoteReminderConfig? = null,
        isArchived: Boolean? = null,
        trashedAt: Long? = null,
    ): EncryptedNoteEntity = withContext(Dispatchers.Default) {
        val now = System.currentTimeMillis()
        val noteId = id ?: UUID.randomUUID().toString()
        val existing = id?.let { dao.getNoteById(it) }
        val cleanTitle = title.trim().ifEmpty { "Untitled Note" }
        val cleanBody = NoteEnvelopeCodec.unpack(body).textBody
        val packedPayload = NoteEnvelopeCodec.pack(cleanBody, images, reminder)

        val titlePayload = crypto.encryptWithMasterKey(cleanTitle)
        val noteSalt = if (lockMode == NoteLockMode.CUSTOM_PIN) crypto.generateSaltBase64() else ""
        val bodyPayload = when (lockMode) {
            NoteLockMode.CUSTOM_PIN -> {
                val pin = customPin?.takeIf { it.length >= 4 }
                    ?: error("Dedicated note PIN must be at least 4 characters")
                crypto.encryptWithCustomPin(packedPayload, pin, noteSalt)
            }
            else -> crypto.encryptWithMasterKey(packedPayload)
        }

        val words = cleanBody.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
        val checklistRegex = Regex("^\\s*- \\[( |x|X)] ", RegexOption.MULTILINE)
        val matches = checklistRegex.findAll(cleanBody).toList()
        val doneCount = matches.count { it.value.contains("x", ignoreCase = true) }
        val versionHash = crypto.sha256Hex("${noteId}:${now}:${bodyPayload.ciphertextBase64}:${titlePayload.ciphertextBase64}")

        val entity = EncryptedNoteEntity(
            id = noteId,
            categoryId = categoryId,
            isPinned = isPinned,
            lockMode = lockMode.name,
            titleCiphertext = titlePayload.ciphertextBase64,
            titleIv = titlePayload.ivBase64,
            bodyCiphertext = bodyPayload.ciphertextBase64,
            bodyIv = bodyPayload.ivBase64,
            noteSalt = noteSalt,
            wordCount = words,
            charCount = cleanBody.length,
            checklistTotal = matches.size,
            checklistDone = doneCount,
            createdAt = existingCreatedAt ?: existing?.createdAt ?: now,
            updatedAt = now,
            versionHash = versionHash,
            isArchived = isArchived ?: existing?.isArchived ?: false,
            trashedAt = trashedAt ?: existing?.trashedAt ?: 0L,
        )
        dao.upsertNote(entity)
        entity
    }

    suspend fun deleteNote(noteId: String) {
        dao.deleteNoteById(noteId)
    }

    suspend fun setNotesArchived(ids: List<String>, archived: Boolean) = withContext(Dispatchers.Default) {
        if (ids.isEmpty()) return@withContext
        dao.setNotesArchived(ids, archived, System.currentTimeMillis())
    }

    suspend fun trashNotes(ids: List<String>) = withContext(Dispatchers.Default) {
        if (ids.isEmpty()) return@withContext
        val now = System.currentTimeMillis()
        dao.setNotesTrashed(ids, trashedAt = now, updatedAt = now)
    }

    suspend fun restoreNotes(ids: List<String>) = withContext(Dispatchers.Default) {
        if (ids.isEmpty()) return@withContext
        dao.setNotesTrashed(ids, trashedAt = 0L, updatedAt = System.currentTimeMillis())
    }

    suspend fun permanentlyDeleteNotes(ids: List<String>) = withContext(Dispatchers.Default) {
        if (ids.isEmpty()) return@withContext
        dao.deleteNotesByIds(ids)
    }

    suspend fun emptyTrash(): List<String> = withContext(Dispatchers.Default) {
        val trashedIds = dao.getAllNotesSnapshot().filter { it.trashedAt > 0L }.map { it.id }
        if (trashedIds.isNotEmpty()) {
            dao.emptyTrash()
        }
        trashedIds
    }

    suspend fun purgeExpiredTrash(): List<String> = withContext(Dispatchers.Default) {
        val cutoff = System.currentTimeMillis() - FilterKeys.TRASH_RETENTION_MS
        val expiredIds = dao.getAllNotesSnapshot()
            .filter { it.trashedAt in 1L..cutoff }
            .map { it.id }
        if (expiredIds.isNotEmpty()) {
            dao.purgeExpiredTrash(cutoff)
        }
        expiredIds
    }

    suspend fun moveNotesCategory(ids: List<String>, categoryId: String) = withContext(Dispatchers.Default) {
        if (ids.isEmpty()) return@withContext
        dao.moveNotesCategory(ids, categoryId, System.currentTimeMillis())
    }

    suspend fun setDuressPin(pin: String) = withContext(Dispatchers.Default) {
        val clean = pin.trim()
        require(clean.length >= 4) { "Duress PIN must be at least 4 characters" }
        val salt = crypto.generateSaltBase64()
        val chars = clean.toCharArray()
        val derived = try {
            crypto.deriveKeyBytes(chars, android.util.Base64.decode(salt, android.util.Base64.NO_WRAP))
        } finally {
            chars.fill('\u0000')
        }
        val verifier = crypto.computeVerifierBase64(derived, salt)
        derived.fill(0)
        preferences.saveDuressCredentials(salt, verifier)
        logSyncEvent("DURESS_PIN_SET", "OK", "Configured decoy / duress lock PIN")
    }

    suspend fun clearDuressPin() = withContext(Dispatchers.Default) {
        preferences.clearDuressCredentials()
        logSyncEvent("DURESS_PIN_CLEAR", "OK", "Removed decoy / duress lock PIN")
    }

    suspend fun verifyDuressPin(pin: String): Boolean = withContext(Dispatchers.Default) {
        val prefs = preferences.current()
        if (!prefs.hasDuressPin) return@withContext false
        crypto.verifyPassphraseOnly(
            passphrase = pin.trim(),
            saltBase64 = prefs.duressSaltBase64,
            expectedVerifierBase64 = prefs.duressVerifierBase64,
            iterations = prefs.iterations,
        )
    }

    /**
     * Rotates the vault Master Password, generating a new PBKDF2 salt and re-encrypting
     * all note titles plus all non-CUSTOM_PIN note bodies with the new AES-256-GCM key.
     * Caller owns and zeroes the returned new master key ByteArray.
     */
    suspend fun changeMasterPassword(
        currentPassword: String,
        newPassword: String,
    ): Result<ByteArray> = withContext(Dispatchers.Default) {
        runCatching {
            require(newPassword.length >= 6) { "New Master Password must be at least 6 characters" }
            val prefs = preferences.current()
            require(prefs.isVaultInitialized) { "Vault is not initialized" }
            val currentValid = crypto.verifyPassphraseOnly(
                passphrase = currentPassword,
                saltBase64 = prefs.masterSaltBase64,
                expectedVerifierBase64 = prefs.masterVerifierBase64,
                iterations = prefs.iterations,
            )
            require(currentValid) { "Current Master Password is incorrect" }

            val allNotes = dao.getAllNotesSnapshot()
            // Decrypt titles and non-custom-PIN bodies using the current active session key first
            val decryptedTitles = mutableMapOf<String, String>()
            val decryptedBodies = mutableMapOf<String, String>()
            for (entity in allNotes) {
                val mode = NoteLockMode.entries.firstOrNull { it.name == entity.lockMode } ?: NoteLockMode.NONE
                val titlePlain = runCatching {
                    crypto.decryptWithMasterKey(entity.titleCiphertext, entity.titleIv)
                }.getOrElse {
                    crypto.decryptWithLegacyZeroKey(entity.titleCiphertext, entity.titleIv) ?: "Recovered Note"
                }
                decryptedTitles[entity.id] = titlePlain
                if (mode != NoteLockMode.CUSTOM_PIN) {
                    val bodyPlain = runCatching {
                        crypto.decryptWithMasterKey(entity.bodyCiphertext, entity.bodyIv)
                    }.getOrElse {
                        crypto.decryptWithLegacyZeroKey(entity.bodyCiphertext, entity.bodyIv).orEmpty()
                    }
                    decryptedBodies[entity.id] = bodyPlain
                }
            }

            // Switch CryptoService to the newly derived key and re-encrypt every entry
            val newSalt = crypto.generateSaltBase64()
            val (newVerifier, newKeyBytes) = crypto.initializeSession(
                masterPassword = newPassword,
                saltBase64 = newSalt,
                iterations = prefs.iterations,
            )

            val now = System.currentTimeMillis()
            val reEncrypted = allNotes.map { entity ->
                val titlePayload = crypto.encryptWithMasterKey(decryptedTitles[entity.id].orEmpty())
                val bodyPlain = decryptedBodies[entity.id]
                val bodyPayload = if (bodyPlain != null) {
                    crypto.encryptWithMasterKey(bodyPlain)
                } else {
                    null
                }
                val newBodyCipher = bodyPayload?.ciphertextBase64 ?: entity.bodyCiphertext
                val newBodyIv = bodyPayload?.ivBase64 ?: entity.bodyIv
                val versionHash = crypto.sha256Hex("${entity.id}:$now:$newBodyCipher:${titlePayload.ciphertextBase64}")
                entity.copy(
                    titleCiphertext = titlePayload.ciphertextBase64,
                    titleIv = titlePayload.ivBase64,
                    bodyCiphertext = newBodyCipher,
                    bodyIv = newBodyIv,
                    updatedAt = now,
                    versionHash = versionHash,
                )
            }
            if (reEncrypted.isNotEmpty()) {
                dao.upsertNotes(reEncrypted)
            }
            preferences.saveMasterCredentials(newSalt, newVerifier, prefs.iterations)
            logSyncEvent(
                "MASTER_KEY_ROTATION",
                "OK",
                "Rotated Master Password & re-encrypted ${reEncrypted.size} notes with new salt",
            )
            newKeyBytes
        }
    }

    suspend fun toggleNoteFavorite(noteId: String): EncryptedNoteEntity? = withContext(Dispatchers.Default) {
        val existing = dao.getNoteById(noteId) ?: return@withContext null
        val now = System.currentTimeMillis()
        val updatedHash = crypto.sha256Hex("${existing.id}:$now:${existing.bodyCiphertext}:${existing.titleCiphertext}")
        val updated = existing.copy(
            isPinned = !existing.isPinned,
            updatedAt = now,
            versionHash = updatedHash,
        )
        dao.upsertNote(updated)
        updated
    }

    suspend fun createSampleSecurityGuideNote() {
        val sampleBody = """
            # CipherVault Security Architecture
            
            Your notes are encrypted **locally** before reaching storage or Google cloud backup.
            
            - [x] AES-256-GCM authenticated encryption enabled
            - [x] PBKDF2-SHA256 (${CryptoSpecs.PBKDF2_ITERATIONS} rounds) active
            - [ ] Set a dedicated PIN on sensitive credentials
            - [ ] Export your first `.enc.json` offline backup
            
            ```
            cipher: AES-256-GCM (128-bit auth tag)
            iv:     12 bytes CSPRNG per note
            salt:   16 bytes random
            sync:   Automated Google Sign-In ciphertext backup
            ```
        """.trimIndent()
        saveNote(
            id = null,
            title = "Welcome to CipherVault",
            body = sampleBody,
            categoryId = "cat_personal",
            isPinned = true,
            lockMode = NoteLockMode.NONE,
            customPin = null,
        )
    }

    suspend fun upsertCategory(id: String?, name: String, colorHex: Long): CategoryEntity? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        val entity = CategoryEntity(
            id = id ?: "cat_${UUID.randomUUID().toString().take(8)}",
            name = trimmed,
            colorHex = colorHex,
            isDefault = false,
            createdAt = System.currentTimeMillis(),
        )
        dao.upsertCategory(entity)
        return entity
    }

    suspend fun deleteCategory(categoryId: String) {
        val fallback = dao.getAllCategoriesSnapshot().firstOrNull { it.id != categoryId }?.id
            ?: "cat_personal"
        dao.reassignNotesCategory(categoryId, fallback)
        dao.deleteCategoryById(categoryId)
    }

    suspend fun getAllNotesSnapshot(): List<EncryptedNoteEntity> = dao.getAllNotesSnapshot()
    suspend fun getAllCategoriesSnapshot(): List<CategoryEntity> = dao.getAllCategoriesSnapshot()

    suspend fun mergeEncryptedRecords(
        incomingCategories: List<CategoryEntity>,
        incomingNotes: List<EncryptedNoteEntity>,
    ): BackupMergeSummary {
        val localCats = dao.getAllCategoriesSnapshot().associateBy { it.id }
        val catsToInsert = incomingCategories.filter { it.id !in localCats }
        if (catsToInsert.isNotEmpty()) {
            dao.upsertCategories(catsToInsert)
        }

        val localNotes = dao.getAllNotesSnapshot().associateBy { it.id }
        var added = 0
        var updated = 0
        var skipped = 0
        val notesToUpsert = mutableListOf<EncryptedNoteEntity>()

        for (note in incomingNotes) {
            val existing = localNotes[note.id]
            when {
                existing == null -> {
                    notesToUpsert += note
                    added++
                }
                note.updatedAt > existing.updatedAt -> {
                    notesToUpsert += note
                    updated++
                }
                else -> skipped++
            }
        }
        if (notesToUpsert.isNotEmpty()) {
            dao.upsertNotes(notesToUpsert)
        }
        return BackupMergeSummary(added, updated, skipped, catsToInsert.size)
    }

    suspend fun replaceAllEncryptedRecords(
        incomingCategories: List<CategoryEntity>,
        incomingNotes: List<EncryptedNoteEntity>,
    ) {
        dao.deleteAllNotes()
        dao.deleteAllCategories()
        if (incomingCategories.isNotEmpty()) {
            dao.upsertCategories(incomingCategories)
        } else {
            seedDefaultCategories()
        }
        if (incomingNotes.isNotEmpty()) {
            dao.upsertNotes(incomingNotes)
        }
    }

    suspend fun logSyncEvent(action: String, status: String, detail: String) {
        dao.insertSyncLog(
            SyncLogEntity(
                timestamp = System.currentTimeMillis(),
                action = action,
                status = status,
                detail = detail,
            ),
        )
    }

    suspend fun setAutoLockOption(option: AutoLockOption) = preferences.setAutoLockOption(option)
    suspend fun setNoteLockTimeout(option: NoteLockTimeout) = preferences.setNoteLockTimeout(option)
    suspend fun setPrivacyBlur(enabled: Boolean) = preferences.setPrivacyBlur(enabled)
    suspend fun setFlagSecure(enabled: Boolean) = preferences.setFlagSecure(enabled)
    suspend fun setBiometricEnabled(enabled: Boolean) = preferences.setBiometricEnabled(enabled)
    suspend fun setGridView(isGrid: Boolean) = preferences.setGridView(isGrid)
    suspend fun setViewMode(mode: ViewMode) = preferences.setViewMode(mode)
    suspend fun setAutoSync(enabled: Boolean) = preferences.setAutoSync(enabled)
    suspend fun setUpdateSourceUrl(url: String) = preferences.setUpdateSourceUrl(url)
    suspend fun setGithubRepoSlug(repoSlug: String) = preferences.setGithubRepoSlug(repoSlug)
    suspend fun setIncludePreReleases(enabled: Boolean) = preferences.setIncludePreReleases(enabled)
    suspend fun setAutoCheckUpdates(enabled: Boolean) = preferences.setAutoCheckUpdates(enabled)
    suspend fun setLastUpdateCheckAt(timestamp: Long) = preferences.setLastUpdateCheckAt(timestamp)

    suspend fun wipeLocalVault() {
        crypto.lockAndPurge()
        dao.deleteAllNotes()
        dao.deleteAllCategories()
        dao.deleteAllSyncLogs()
        preferences.wipeAll()
    }
}
