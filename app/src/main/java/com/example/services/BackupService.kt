package com.example.services

import com.example.data.local.CategoryEntity
import com.example.data.local.EncryptedNoteEntity
import com.example.data.model.BackupInspection
import com.example.data.model.BackupMergeSummary
import com.example.data.model.CryptoSpecs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ParsedBackupPayload(
    val schemaVersion: Int,
    val exportedAt: Long,
    val saltBase64: String,
    val iterations: Int,
    val categories: List<CategoryEntity>,
    val notes: List<EncryptedNoteEntity>,
    val checksumHex: String,
)

/**
 * Handles encrypted `.enc.json` vault envelope serialization, integrity verification,
 * timestamped export naming, and safe Merge/Replace restore logic.
 */
class BackupService(
    private val storage: StorageService,
    private val crypto: CryptoService,
) {
    fun buildTimestampedFileName(): String {
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return "ciphervault_backup_$dateStr.enc.json"
    }

    suspend fun exportEncryptedEnvelopeJson(): String = withContext(Dispatchers.Default) {
        val prefs = storage.preferences.current()
        val categories = storage.getAllCategoriesSnapshot()
        val notes = storage.getAllNotesSnapshot()
        val exportedAt = System.currentTimeMillis()

        val categoriesArray = JSONArray()
        categories.forEach { cat ->
            categoriesArray.put(
                JSONObject()
                    .put("id", cat.id)
                    .put("name", cat.name)
                    .put("colorHex", cat.colorHex)
                    .put("isDefault", cat.isDefault)
                    .put("createdAt", cat.createdAt),
            )
        }

        val notesArray = JSONArray()
        notes.forEach { n ->
            notesArray.put(
                JSONObject()
                    .put("id", n.id)
                    .put("categoryId", n.categoryId)
                    .put("isPinned", n.isPinned)
                    .put("lockMode", n.lockMode)
                    .put("titleCiphertext", n.titleCiphertext)
                    .put("titleIv", n.titleIv)
                    .put("bodyCiphertext", n.bodyCiphertext)
                    .put("bodyIv", n.bodyIv)
                    .put("noteSalt", n.noteSalt)
                    .put("wordCount", n.wordCount)
                    .put("charCount", n.charCount)
                    .put("checklistTotal", n.checklistTotal)
                    .put("checklistDone", n.checklistDone)
                    .put("createdAt", n.createdAt)
                    .put("updatedAt", n.updatedAt)
                    .put("versionHash", n.versionHash)
                    .put("isArchived", n.isArchived)
                    .put("trashedAt", n.trashedAt),
            )
        }

        val payloadObj = JSONObject()
            .put("app", "CipherVault")
            .put("schemaVersion", CryptoSpecs.BACKUP_SCHEMA_VERSION)
            .put("exportedAt", exportedAt)
            .put("cipher", CryptoSpecs.CIPHER_ALGORITHM)
            .put(
                "kdf",
                JSONObject()
                    .put("algorithm", CryptoSpecs.KDF_ALGORITHM)
                    .put("iterations", prefs.iterations)
                    .put("salt", prefs.masterSaltBase64),
            )
            .put("categories", categoriesArray)
            .put("notes", notesArray)

        val checksum = crypto.sha256Hex(payloadObj.toString())

        JSONObject()
            .put("envelope", payloadObj)
            .put("checksum", checksum)
            .toString(2)
    }

    suspend fun inspectBackup(rawJson: String, fileName: String): Result<BackupInspection> =
        withContext(Dispatchers.Default) {
            runCatching {
                val root = JSONObject(rawJson)
                val envelope = root.getJSONObject("envelope")
                val expectedChecksum = root.optString("checksum", "")
                val computedChecksum = crypto.sha256Hex(envelope.toString())
                val checksumValid = expectedChecksum.isNotBlank() &&
                    crypto.constantTimeEquals(computedChecksum, expectedChecksum)

                val kdf = envelope.getJSONObject("kdf")
                val salt = kdf.optString("salt", "")
                val currentSalt = storage.preferences.current().masterSaltBase64

                BackupInspection(
                    rawJson = rawJson,
                    schemaVersion = envelope.optInt("schemaVersion", 1),
                    exportedAt = envelope.optLong("exportedAt", 0L),
                    noteCount = envelope.getJSONArray("notes").length(),
                    categoryCount = envelope.getJSONArray("categories").length(),
                    checksumHex = computedChecksum.take(16).uppercase(),
                    checksumValid = checksumValid,
                    matchesCurrentVaultSalt = salt.isNotBlank() && salt == currentSalt,
                    fileName = fileName,
                )
            }
        }

    fun parsePayload(rawJson: String): ParsedBackupPayload {
        val root = JSONObject(rawJson)
        val envelope = root.getJSONObject("envelope")
        val kdf = envelope.getJSONObject("kdf")

        val cats = mutableListOf<CategoryEntity>()
        val catsJson = envelope.getJSONArray("categories")
        for (i in 0 until catsJson.length()) {
            val c = catsJson.getJSONObject(i)
            cats += CategoryEntity(
                id = c.getString("id"),
                name = c.getString("name"),
                colorHex = c.getLong("colorHex"),
                isDefault = c.optBoolean("isDefault", false),
                createdAt = c.optLong("createdAt", System.currentTimeMillis()),
            )
        }

        val notes = mutableListOf<EncryptedNoteEntity>()
        val notesJson = envelope.getJSONArray("notes")
        for (i in 0 until notesJson.length()) {
            val n = notesJson.getJSONObject(i)
            notes += EncryptedNoteEntity(
                id = n.getString("id"),
                categoryId = n.getString("categoryId"),
                isPinned = n.optBoolean("isPinned", false),
                lockMode = n.optString("lockMode", "NONE"),
                titleCiphertext = n.getString("titleCiphertext"),
                titleIv = n.getString("titleIv"),
                bodyCiphertext = n.getString("bodyCiphertext"),
                bodyIv = n.getString("bodyIv"),
                noteSalt = n.optString("noteSalt", ""),
                wordCount = n.optInt("wordCount", 0),
                charCount = n.optInt("charCount", 0),
                checklistTotal = n.optInt("checklistTotal", 0),
                checklistDone = n.optInt("checklistDone", 0),
                createdAt = n.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = n.optLong("updatedAt", System.currentTimeMillis()),
                versionHash = n.optString("versionHash", ""),
                isArchived = n.optBoolean("isArchived", false),
                trashedAt = n.optLong("trashedAt", 0L),
            )
        }

        return ParsedBackupPayload(
            schemaVersion = envelope.optInt("schemaVersion", 1),
            exportedAt = envelope.optLong("exportedAt", 0L),
            saltBase64 = kdf.optString("salt", ""),
            iterations = kdf.optInt("iterations", CryptoSpecs.PBKDF2_ITERATIONS),
            categories = cats,
            notes = notes,
            checksumHex = root.optString("checksum", ""),
        )
    }

    suspend fun restoreMerge(rawJson: String): BackupMergeSummary = withContext(Dispatchers.Default) {
        val payload = parsePayload(rawJson)
        val summary = storage.mergeEncryptedRecords(payload.categories, payload.notes)
        storage.logSyncEvent(
            "LOCAL_RESTORE_MERGE",
            "OK",
            "+${summary.addedNotes} added, ${summary.updatedNotes} updated, ${summary.skippedOlderNotes} kept newer",
        )
        summary
    }

    suspend fun restoreReplace(rawJson: String) = withContext(Dispatchers.Default) {
        val payload = parsePayload(rawJson)
        storage.replaceAllEncryptedRecords(payload.categories, payload.notes)
        storage.logSyncEvent(
            "LOCAL_RESTORE_REPLACE",
            "OK",
            "Replaced vault with ${payload.notes.size} notes and ${payload.categories.size} categories",
        )
    }
}
