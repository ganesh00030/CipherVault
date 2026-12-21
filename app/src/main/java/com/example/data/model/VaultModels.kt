package com.example.data.model

enum class SyncStatus(val label: String) {
    SYNCED("Synced"),
    SYNCING("Syncing"),
    OFFLINE("Offline"),
    UNLINKED("Unlinked"),
    ERROR("Error"),
}

enum class SortOption(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    ALPHABETICAL("Alphabetical"),
    CATEGORY("Category"),
    LOCKED_FIRST("Locked First"),
}

enum class ViewMode(val label: String) {
    LIST("List"),
    DETAILS("Details"),
    GRID("Grid"),
    LARGE_GRID("Large Grid"),
}

enum class AutoLockOption(val label: String, val timeoutMs: Long) {
    ONE_MIN("1 min", 60_000L),
    FIVE_MIN("5 min", 300_000L),
    FIFTEEN_MIN("15 min", 900_000L),
    IMMEDIATE("Immediate on background", 0L),
}

enum class NoteLockTimeout(
    val label: String,
    val timeoutMs: Long,
    val lockOnAppClose: Boolean,
) {
    FIVE_MIN_AND_CLOSE("5 min · Instant on close", 300_000L, true),
    FIVE_MIN("5 min inactivity", 300_000L, false),
    IMMEDIATE("Instant on app close", 0L, true),
}

enum class NoteLockMode(val label: String, val subtitle: String) {
    NONE("Standard", "Unlocked whenever Vault is open"),
    MASTER_KEY("Vault Key Lock", "Masks preview & requires master unlock"),
    CUSTOM_PIN("Dedicated PIN", "Encrypted with its own separate PIN"),
}

enum class BackupImportMode(val label: String, val description: String) {
    MERGE("Merge", "Adds new notes and keeps the newest updatedAt version without wiping existing data."),
    REPLACE("Replace", "Overwrites the local vault after verifying your Master Password."),
}

data class CategoryItem(
    val id: String,
    val name: String,
    val colorHex: Long,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

data class NoteSummary(
    val id: String,
    val title: String,
    val preview: String,
    val categoryId: String,
    val isPinned: Boolean,
    val lockMode: NoteLockMode,
    val updatedAt: Long,
    val createdAt: Long,
    val ivPreview: String,
    val versionHash: String,
    val wordCount: Int,
    val charCount: Int,
    val checklistTotal: Int,
    val checklistDone: Int,
    val isTitleMasked: Boolean,
    val imageCount: Int = 0,
    val reminder: NoteReminderConfig? = null,
    val isArchived: Boolean = false,
    val trashedAt: Long = 0L,
)

data class DecryptedNote(
    val id: String,
    val title: String,
    val body: String,
    val categoryId: String,
    val isPinned: Boolean,
    val lockMode: NoteLockMode,
    val createdAt: Long,
    val updatedAt: Long,
    val ivBase64: String,
    val versionHash: String,
    val images: List<NoteImageAttachment> = emptyList(),
    val reminder: NoteReminderConfig? = null,
    val isArchived: Boolean = false,
    val trashedAt: Long = 0L,
)

data class SyncLogItem(
    val id: Long,
    val timestamp: Long,
    val action: String,
    val status: String,
    val detail: String,
)

data class BackupInspection(
    val rawJson: String,
    val schemaVersion: Int,
    val exportedAt: Long,
    val noteCount: Int,
    val categoryCount: Int,
    val checksumHex: String,
    val checksumValid: Boolean,
    val matchesCurrentVaultSalt: Boolean,
    val fileName: String,
)

data class BackupMergeSummary(
    val addedNotes: Int,
    val updatedNotes: Int,
    val skippedOlderNotes: Int,
    val mergedCategories: Int,
)

sealed interface VaultScreen {
    data object Dashboard : VaultScreen
    data class Editor(
        val noteId: String?,
        val unlockedPin: String? = null,
        val startAsChecklist: Boolean = false,
    ) : VaultScreen
    data object Settings : VaultScreen
    data object Updater : VaultScreen
}

sealed interface PendingUnlockAction {
    data class OpenNote(val note: NoteSummary) : PendingUnlockAction
    data class ReplaceBackup(val inspection: BackupInspection) : PendingUnlockAction
    data object ExportBackup : PendingUnlockAction
}

object CryptoSpecs {
    const val CIPHER_ALGORITHM = "AES-256-GCM"
    const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    const val PBKDF2_ITERATIONS = 120_000
    const val SALT_BYTES = 16
    const val IV_BYTES = 12
    const val KEY_BITS = 256
    const val GCM_TAG_BITS = 128
    const val DRIVE_FOLDER_NAME = "CipherVault"
    const val DRIVE_BACKUP_FILE = "ciphervault_notes_backup.enc.json"
    const val BACKUP_SCHEMA_VERSION = 2
}

object FilterKeys {
    const val FAVORITES = "__favorites__"
    const val REMINDERS = "__reminders__"
    const val ATTACHMENTS = "__attachments__"
    const val ARCHIVE = "__archive__"
    const val TRASH = "__trash__"
    const val TRASH_RETENTION_DAYS = 30
    const val TRASH_RETENTION_MS = TRASH_RETENTION_DAYS * 24L * 60L * 60L * 1000L
}
