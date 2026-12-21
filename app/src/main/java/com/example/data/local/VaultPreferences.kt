package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AutoLockOption
import com.example.data.model.CryptoSpecs
import com.example.data.model.NoteLockTimeout
import com.example.data.model.ViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.vaultDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ciphervault_prefs",
)

data class VaultPrefsState(
    val isVaultInitialized: Boolean = false,
    val masterSaltBase64: String = "",
    val masterVerifierBase64: String = "",
    val iterations: Int = CryptoSpecs.PBKDF2_ITERATIONS,
    val autoLockOption: AutoLockOption = AutoLockOption.FIVE_MIN,
    val noteLockTimeout: NoteLockTimeout = NoteLockTimeout.FIVE_MIN_AND_CLOSE,
    val privacyBlurEnabled: Boolean = true,
    val flagSecureEnabled: Boolean = false,
    val biometricEnabled: Boolean = true,
    val isGridView: Boolean = true,
    val viewMode: ViewMode = ViewMode.GRID,
    val autoSyncEnabled: Boolean = true,
    val driveAccountEmail: String = "",
    val driveFileId: String = "",
    val lastSyncedAt: Long = 0L,
    val duressSaltBase64: String = "",
    val duressVerifierBase64: String = "",
    val updateSourceUrl: String = "",
    val githubRepoSlug: String = DEFAULT_GITHUB_REPO,
    val includePreReleases: Boolean = false,
    val autoCheckUpdates: Boolean = false,
    val lastUpdateCheckAt: Long = 0L,
) {
    val hasDuressPin: Boolean get() = duressSaltBase64.isNotBlank() && duressVerifierBase64.isNotBlank()

    companion object {
        const val DEFAULT_GITHUB_REPO = "ganesh00030/CipherVault"
    }
}

class VaultPreferences(private val context: Context) {
    private object Keys {
        val MASTER_SALT = stringPreferencesKey("master_salt_b64")
        val MASTER_VERIFIER = stringPreferencesKey("master_verifier_b64")
        val ITERATIONS = intPreferencesKey("pbkdf2_iterations")
        val AUTO_LOCK = stringPreferencesKey("auto_lock_option")
        val NOTE_LOCK_TIMEOUT = stringPreferencesKey("note_lock_timeout")
        val PRIVACY_BLUR = booleanPreferencesKey("privacy_blur_enabled")
        val FLAG_SECURE = booleanPreferencesKey("flag_secure_enabled")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val IS_GRID_VIEW = booleanPreferencesKey("is_grid_view")
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val AUTO_SYNC = booleanPreferencesKey("auto_sync_enabled")
        val DRIVE_EMAIL = stringPreferencesKey("drive_account_email")
        val DRIVE_FILE_ID = stringPreferencesKey("drive_file_id")
        val LAST_SYNCED_AT = longPreferencesKey("last_synced_at")
        val DURESS_SALT = stringPreferencesKey("duress_salt_b64")
        val DURESS_VERIFIER = stringPreferencesKey("duress_verifier_b64")
        val UPDATE_SOURCE_URL = stringPreferencesKey("update_source_url")
        val GITHUB_REPO_SLUG = stringPreferencesKey("github_repo_slug")
        val INCLUDE_PRERELEASES = booleanPreferencesKey("include_prereleases")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val LAST_UPDATE_CHECK_AT = longPreferencesKey("last_update_check_at")
    }

    val stateFlow: Flow<VaultPrefsState> = context.vaultDataStore.data.map { prefs ->
        val salt = prefs[Keys.MASTER_SALT].orEmpty()
        val verifier = prefs[Keys.MASTER_VERIFIER].orEmpty()
        val lockName = prefs[Keys.AUTO_LOCK].orEmpty()
        val lockOption = AutoLockOption.entries.firstOrNull { it.name == lockName }
            ?: AutoLockOption.FIVE_MIN
        val noteLockName = prefs[Keys.NOTE_LOCK_TIMEOUT].orEmpty()
        val noteLockTimeout = NoteLockTimeout.entries.firstOrNull { it.name == noteLockName }
            ?: NoteLockTimeout.FIVE_MIN_AND_CLOSE
        val legacyGrid = prefs[Keys.IS_GRID_VIEW] ?: true
        val viewModeName = prefs[Keys.VIEW_MODE].orEmpty()
        val viewMode = ViewMode.entries.firstOrNull { it.name == viewModeName }
            ?: if (legacyGrid) ViewMode.GRID else ViewMode.LIST

        VaultPrefsState(
            isVaultInitialized = salt.isNotBlank() && verifier.isNotBlank(),
            masterSaltBase64 = salt,
            masterVerifierBase64 = verifier,
            iterations = prefs[Keys.ITERATIONS] ?: CryptoSpecs.PBKDF2_ITERATIONS,
            autoLockOption = lockOption,
            noteLockTimeout = noteLockTimeout,
            privacyBlurEnabled = prefs[Keys.PRIVACY_BLUR] ?: true,
            flagSecureEnabled = prefs[Keys.FLAG_SECURE] ?: false,
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: true,
            isGridView = viewMode == ViewMode.GRID || viewMode == ViewMode.LARGE_GRID,
            viewMode = viewMode,
            autoSyncEnabled = prefs[Keys.AUTO_SYNC] ?: true,
            driveAccountEmail = prefs[Keys.DRIVE_EMAIL].orEmpty(),
            driveFileId = prefs[Keys.DRIVE_FILE_ID].orEmpty(),
            lastSyncedAt = prefs[Keys.LAST_SYNCED_AT] ?: 0L,
            duressSaltBase64 = prefs[Keys.DURESS_SALT].orEmpty(),
            duressVerifierBase64 = prefs[Keys.DURESS_VERIFIER].orEmpty(),
            updateSourceUrl = prefs[Keys.UPDATE_SOURCE_URL].orEmpty(),
            githubRepoSlug = prefs[Keys.GITHUB_REPO_SLUG].orEmpty().ifBlank { VaultPrefsState.DEFAULT_GITHUB_REPO },
            includePreReleases = prefs[Keys.INCLUDE_PRERELEASES] ?: false,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: false,
            lastUpdateCheckAt = prefs[Keys.LAST_UPDATE_CHECK_AT] ?: 0L,
        )
    }

    suspend fun current(): VaultPrefsState = stateFlow.first()

    suspend fun saveMasterCredentials(saltBase64: String, verifierBase64: String, iterations: Int) {
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.MASTER_SALT] = saltBase64
            prefs[Keys.MASTER_VERIFIER] = verifierBase64
            prefs[Keys.ITERATIONS] = iterations
        }
    }

    suspend fun setAutoLockOption(option: AutoLockOption) {
        context.vaultDataStore.edit { it[Keys.AUTO_LOCK] = option.name }
    }

    suspend fun setNoteLockTimeout(option: NoteLockTimeout) {
        context.vaultDataStore.edit { it[Keys.NOTE_LOCK_TIMEOUT] = option.name }
    }

    suspend fun setPrivacyBlur(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.PRIVACY_BLUR] = enabled }
    }

    suspend fun setFlagSecure(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.FLAG_SECURE] = enabled }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setGridView(isGrid: Boolean) {
        val next = if (isGrid) ViewMode.GRID else ViewMode.LIST
        setViewMode(next)
    }

    suspend fun setViewMode(mode: ViewMode) {
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.VIEW_MODE] = mode.name
            prefs[Keys.IS_GRID_VIEW] = (mode == ViewMode.GRID || mode == ViewMode.LARGE_GRID)
        }
    }

    suspend fun setAutoSync(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.AUTO_SYNC] = enabled }
    }

    suspend fun setDriveMetadata(email: String, fileId: String, lastSyncedAt: Long) {
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.DRIVE_EMAIL] = email
            prefs[Keys.DRIVE_FILE_ID] = fileId
            prefs[Keys.LAST_SYNCED_AT] = lastSyncedAt
        }
    }

    suspend fun clearDriveMetadata() {
        context.vaultDataStore.edit { prefs ->
            prefs.remove(Keys.DRIVE_EMAIL)
            prefs.remove(Keys.DRIVE_FILE_ID)
            prefs.remove(Keys.LAST_SYNCED_AT)
        }
    }

    suspend fun saveDuressCredentials(saltBase64: String, verifierBase64: String) {
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.DURESS_SALT] = saltBase64
            prefs[Keys.DURESS_VERIFIER] = verifierBase64
        }
    }

    suspend fun clearDuressCredentials() {
        context.vaultDataStore.edit { prefs ->
            prefs.remove(Keys.DURESS_SALT)
            prefs.remove(Keys.DURESS_VERIFIER)
        }
    }

    suspend fun setUpdateSourceUrl(url: String) {
        context.vaultDataStore.edit { it[Keys.UPDATE_SOURCE_URL] = url.trim() }
    }

    suspend fun setGithubRepoSlug(repoSlug: String) {
        val clean = repoSlug.trim().ifBlank { VaultPrefsState.DEFAULT_GITHUB_REPO }
        context.vaultDataStore.edit { it[Keys.GITHUB_REPO_SLUG] = clean }
    }

    suspend fun setIncludePreReleases(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.INCLUDE_PRERELEASES] = enabled }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun setLastUpdateCheckAt(timestamp: Long) {
        context.vaultDataStore.edit { it[Keys.LAST_UPDATE_CHECK_AT] = timestamp }
    }

    suspend fun wipeAll() {
        context.vaultDataStore.edit { it.clear() }
    }
}
