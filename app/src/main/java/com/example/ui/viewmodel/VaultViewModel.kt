package com.example.ui.viewmodel

import android.app.Application
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.VaultDatabase
import com.example.data.local.VaultPreferences
import com.example.data.local.VaultPrefsState
import com.example.data.model.AutoLockOption
import com.example.data.model.BackupInspection
import com.example.data.model.CategoryItem
import com.example.data.model.DecryptedNote
import com.example.data.model.FilterKeys
import com.example.data.model.NoteImageAttachment
import com.example.data.model.NoteLockMode
import com.example.data.model.NoteLockTimeout
import com.example.data.model.NoteReminderConfig
import com.example.data.model.NoteSummary
import com.example.data.model.PendingUnlockAction
import com.example.data.model.SortOption
import com.example.data.model.SyncLogItem
import com.example.data.model.SyncStatus
import com.example.data.model.VaultScreen
import com.example.data.model.ViewMode
import com.example.services.AppUpdateState
import com.example.services.AppUpdaterService
import com.example.services.BackupService
import com.example.services.BiometricCapability
import com.example.services.BiometricService
import com.example.services.CloudBackupService
import com.example.services.CryptoService
import com.example.services.LanServerState
import com.example.services.LanWebServer
import com.example.services.ReminderScheduler
import com.example.services.SearchExecutionResult
import com.example.services.StorageService
import com.example.services.VaultSearchEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class VaultUiState(
    val isLoading: Boolean = true,
    val isVaultInitialized: Boolean = false,
    val isUnlocked: Boolean = false,
    val isDecoyMode: Boolean = false,
    val isPrivacyObscured: Boolean = false,
    val currentScreen: VaultScreen = VaultScreen.Dashboard,
    val prefs: VaultPrefsState = VaultPrefsState(),
    val biometricCapability: BiometricCapability = BiometricCapability(false, "Checking biometrics…"),
    val canUseBiometricUnlock: Boolean = false,
    val categories: List<CategoryItem> = emptyList(),
    val allNotes: List<NoteSummary> = emptyList(),
    val filteredNotes: List<NoteSummary> = emptyList(),
    val categoryCounts: Map<String, Int> = emptyMap(),
    val favoritesCount: Int = 0,
    val remindersCount: Int = 0,
    val attachmentsCount: Int = 0,
    val archivedCount: Int = 0,
    val trashedCount: Int = 0,
    val selectedCategoryId: String? = null,
    val searchQuery: String = "",
    val sortOption: SortOption = SortOption.NEWEST,
    val selectedNoteIds: Set<String> = emptySet(),
    val syncStatus: SyncStatus = SyncStatus.UNLINKED,
    val syncLogs: List<SyncLogItem> = emptyList(),
    val authError: String? = null,
    val isAuthenticating: Boolean = false,
    val pendingUnlockAction: PendingUnlockAction? = null,
    val activeEditorNote: DecryptedNote? = null,
    val pendingBackupInspection: BackupInspection? = null,
    val showCategoryManager: Boolean = false,
    val isGoogleSignedIn: Boolean = false,
    val isGoogleSigningIn: Boolean = false,
    val googleUserId: String? = null,
    val googleAccountEmail: String = "",
    val notePinError: String? = null,
    val lanServer: LanServerState = LanServerState(),
    val updateState: AppUpdateState = AppUpdateState.Idle,
    val canInstallUpdates: Boolean = false,
    val cachedUpdateBytes: Long = 0L,
    val hasGithubToken: Boolean = false,
    val searchAllFolders: Boolean = false,
    val searchResult: SearchExecutionResult = SearchExecutionResult.EMPTY,
)

data class EditorDraftSnapshot(
    val existingId: String?,
    val title: String,
    val body: String,
    val categoryId: String,
    val isPinned: Boolean,
    val lockMode: NoteLockMode,
    val customPin: String?,
    val existingCreatedAt: Long?,
    val images: List<NoteImageAttachment>,
    val reminder: NoteReminderConfig?,
    val isDirty: Boolean,
)

class VaultViewModel(application: Application) : AndroidViewModel(application) {
    private val database = VaultDatabase.getInstance(application)
    val crypto = CryptoService()
    private val preferences = VaultPreferences(application)
    private val storage = StorageService(database.vaultDao(), preferences, crypto)
    val backupService = BackupService(storage, crypto)
    val cloudBackupService = CloudBackupService(application, storage, crypto)
    val biometricService = BiometricService(application)
    val appUpdaterService = AppUpdaterService(application)
    private val searchEngine = VaultSearchEngine(crypto)
    val lanServer = LanWebServer(
        context = application,
        storage = storage,
        crypto = crypto,
        scope = viewModelScope,
        onNoteMutated = { _ ->
            if (cloudBackupService.isSignedIn() && cloudBackupService.isNetworkOnline()) {
                triggerCloudSync(silentIfUnchanged = true)
            }
        },
    )

    private val _isUnlocked = MutableStateFlow(false)
    private val _isDecoyMode = MutableStateFlow(false)
    private val _isPrivacyObscured = MutableStateFlow(false)
    private val _currentScreen = MutableStateFlow<VaultScreen>(VaultScreen.Dashboard)
    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _searchAllFolders = MutableStateFlow(false)
    private val _searchResult = MutableStateFlow(SearchExecutionResult.EMPTY)
    private val _sortOption = MutableStateFlow(SortOption.NEWEST)
    private val _selectedNoteIds = MutableStateFlow<Set<String>>(emptySet())
    private val _decoyNotes = MutableStateFlow<List<DecryptedNote>>(emptyList())
    private val _syncStatus = MutableStateFlow(SyncStatus.UNLINKED)
    private val _authError = MutableStateFlow<String?>(null)
    private val _isAuthenticating = MutableStateFlow(false)
    private val _pendingUnlockAction = MutableStateFlow<PendingUnlockAction?>(null)
    private val _activeEditorNote = MutableStateFlow<DecryptedNote?>(null)
    private val _pendingBackupInspection = MutableStateFlow<BackupInspection?>(null)
    private val _showCategoryManager = MutableStateFlow(false)
    private val _notePinError = MutableStateFlow<String?>(null)
    private val _googleUserId = MutableStateFlow<String?>(null)
    private val _googleAccountEmail = MutableStateFlow("")
    private val _isGoogleSigningIn = MutableStateFlow(false)
    private val _hasWrappedKey = MutableStateFlow(biometricService.hasWrappedSessionKey())
    private val _appUpdateState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    private val _canInstallUpdates = MutableStateFlow(appUpdaterService.canInstallPackages())
    private val _cachedUpdateBytes = MutableStateFlow(appUpdaterService.cachedApksSizeBytes())
    private val _hasGithubToken = MutableStateFlow(appUpdaterService.hasGithubToken())

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val _exportApprovedEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val exportApprovedEvents: SharedFlow<Unit> = _exportApprovedEvents.asSharedFlow()

    private var autoLockJob: Job? = null
    private var noteAutoLockJob: Job? = null
    private var backgroundTimestamp: Long = 0L
    private var activeLockedNotePausedAt: Long = 0L
    private var awaitingExternalPicker: Boolean = false
    private var externalPickerStartedAt: Long = 0L
    private var lastAutoSyncedUid: String? = null
    private var hasAutoCheckedUpdatesThisSession = false
    private var activeDraftSnapshot: EditorDraftSnapshot? = null

    private val filterBundle = combine(
        _selectedCategoryId,
        _searchQuery,
        _sortOption,
        _isUnlocked,
        _searchResult,
    ) { catId, query, sort, unlocked, searchRes ->
        FilterParams(catId, query, sort, unlocked, searchRes)
    }

    private val dialogBundle = combine(
        _pendingUnlockAction,
        _activeEditorNote,
        _pendingBackupInspection,
        _showCategoryManager,
    ) { pendingUnlock, editorNote, backupInspection, showCat ->
        DialogParams(pendingUnlock, editorNote, backupInspection, showCat)
    }

    private val googleAuthBundle = combine(
        _googleUserId,
        _googleAccountEmail,
        _isGoogleSigningIn,
    ) { uid, email, signingIn ->
        GoogleAuthParams(uid, email, signingIn)
    }

    private val workspaceExtrasBundle = combine(
        _selectedNoteIds,
        _isDecoyMode,
        _decoyNotes,
    ) { selectedIds, decoyMode, decoyNotes ->
        WorkspaceExtrasParams(selectedIds, decoyMode, decoyNotes)
    }

    private val baseUiState: StateFlow<VaultUiState> = combine(
        storage.prefsFlow,
        storage.categoriesFlow,
        storage.encryptedNotesFlow,
        storage.syncLogsFlow,
        filterBundle,
        dialogBundle,
        _currentScreen,
        _syncStatus,
        _authError,
        _isAuthenticating,
        _isPrivacyObscured,
        _notePinError,
        googleAuthBundle,
        _hasWrappedKey,
        workspaceExtrasBundle,
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val prefs = args[0] as VaultPrefsState
        @Suppress("UNCHECKED_CAST")
        val rawCategories = args[1] as List<CategoryItem>
        @Suppress("UNCHECKED_CAST")
        val entities = args[2] as List<com.example.data.local.EncryptedNoteEntity>
        @Suppress("UNCHECKED_CAST")
        val syncLogs = args[3] as List<SyncLogItem>
        val filters = args[4] as FilterParams
        val dialogs = args[5] as DialogParams
        val screen = args[6] as VaultScreen
        val syncStatus = args[7] as SyncStatus
        val authError = args[8] as String?
        val isAuth = args[9] as Boolean
        val isObscured = args[10] as Boolean
        val pinError = args[11] as String?
        val googleAuth = args[12] as GoogleAuthParams
        val hasBioKey = args[13] as Boolean
        val extras = args[14] as WorkspaceExtrasParams

        val categories = if (extras.isDecoyMode) buildDecoyCategories() else rawCategories
        val summaries = when {
            !filters.unlocked -> emptyList()
            extras.isDecoyMode -> extras.decoyNotes.map { buildDecoySummary(it) }
            crypto.isUnlocked() -> entities.map { storage.buildSummary(it) }
            else -> emptyList()
        }

        val activeNonTrashed = summaries.filter { it.trashedAt == 0L }
        val activeMainNotes = activeNonTrashed.filter { !it.isArchived }
        val counts = activeMainNotes.groupingBy { it.categoryId }.eachCount()
        val favoritesCount = activeMainNotes.count { it.isPinned }
        val remindersCount = activeNonTrashed.count { it.reminder != null && it.reminder.enabled }
        val attachmentsCount = activeNonTrashed.count { it.imageCount > 0 }
        val archivedCount = activeNonTrashed.count { it.isArchived }
        val trashedCount = summaries.count { it.trashedAt > 0L }
        val catLookup = categories.associateBy { it.id }

        val trimmedQuery = filters.query.trim()
        val hasFreshEngineResult = trimmedQuery.isNotEmpty() &&
            !filters.searchResult.isSearching &&
            filters.searchResult.query == trimmedQuery

        val filtered = summaries.filter { note ->
            if (hasFreshEngineResult) {
                note.id in filters.searchResult.matches
            } else {
                val catOk = if (filters.searchResult.searchAllFolders && trimmedQuery.isNotEmpty()) {
                    true
                } else {
                    when (filters.categoryId) {
                        null -> !note.isArchived && note.trashedAt == 0L
                        FilterKeys.FAVORITES -> !note.isArchived && note.trashedAt == 0L && note.isPinned
                        FilterKeys.REMINDERS -> note.trashedAt == 0L && note.reminder != null && note.reminder.enabled
                        FilterKeys.ATTACHMENTS -> note.trashedAt == 0L && note.imageCount > 0
                        FilterKeys.ARCHIVE -> note.trashedAt == 0L && note.isArchived
                        FilterKeys.TRASH -> note.trashedAt > 0L
                        else -> !note.isArchived && note.trashedAt == 0L && note.categoryId == filters.categoryId
                    }
                }
                val queryTokens = trimmedQuery.lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
                val searchOk = if (queryTokens.isEmpty()) {
                    true
                } else {
                    val catName = catLookup[note.categoryId]?.name.orEmpty().lowercase()
                    queryTokens.all { tok ->
                        when (tok) {
                            "has:image", "has:images" -> note.imageCount > 0 && note.lockMode == NoteLockMode.NONE
                            "has:reminder" -> note.reminder != null && note.reminder.enabled
                            "is:locked" -> note.lockMode != NoteLockMode.NONE
                            "is:checklist" -> note.checklistTotal > 0 && note.lockMode == NoteLockMode.NONE
                            "is:starred" -> note.isPinned
                            "is:archived" -> note.isArchived
                            "is:trash" -> note.trashedAt > 0L
                            else -> note.title.lowercase().contains(tok) ||
                                (note.lockMode == NoteLockMode.NONE && note.preview.lowercase().contains(tok)) ||
                                catName.contains(tok)
                        }
                    }
                }
                catOk && searchOk
            }
        }.let { list ->
            when {
                hasFreshEngineResult && filters.sortOption == SortOption.NEWEST -> list.sortedWith(
                    compareByDescending<NoteSummary> { filters.searchResult.matches[it.id]?.score ?: 0 }
                        .thenByDescending { it.isPinned }
                        .thenByDescending { it.updatedAt },
                )
                filters.sortOption == SortOption.NEWEST -> list.sortedWith(
                    compareByDescending<NoteSummary> { it.isPinned }.thenByDescending { it.updatedAt },
                )
                filters.sortOption == SortOption.OLDEST -> list.sortedWith(
                    compareByDescending<NoteSummary> { it.isPinned }.thenBy { it.updatedAt },
                )
                filters.sortOption == SortOption.ALPHABETICAL -> list.sortedWith(
                    compareByDescending<NoteSummary> { it.isPinned }.thenBy { it.title.lowercase() },
                )
                filters.sortOption == SortOption.CATEGORY -> list.sortedWith(
                    compareByDescending<NoteSummary> { it.isPinned }
                        .thenBy { catLookup[it.categoryId]?.name.orEmpty().lowercase() }
                        .thenByDescending { it.updatedAt },
                )
                else -> list.sortedWith(
                    compareByDescending<NoteSummary> { it.lockMode != NoteLockMode.NONE }
                        .thenByDescending { it.isPinned }
                        .thenByDescending { it.updatedAt },
                )
            }
        }

        val bioCap = biometricService.checkCapability()
        VaultUiState(
            isLoading = false,
            isVaultInitialized = prefs.isVaultInitialized,
            isUnlocked = filters.unlocked,
            isDecoyMode = extras.isDecoyMode,
            isPrivacyObscured = isObscured,
            currentScreen = screen,
            prefs = prefs,
            biometricCapability = bioCap,
            canUseBiometricUnlock = prefs.biometricEnabled && bioCap.isAvailable && hasBioKey,
            categories = categories,
            allNotes = activeMainNotes,
            filteredNotes = filtered,
            categoryCounts = counts,
            favoritesCount = favoritesCount,
            remindersCount = remindersCount,
            attachmentsCount = attachmentsCount,
            archivedCount = archivedCount,
            trashedCount = trashedCount,
            selectedCategoryId = filters.categoryId,
            searchQuery = filters.query,
            sortOption = filters.sortOption,
            selectedNoteIds = extras.selectedNoteIds.intersect(summaries.map { it.id }.toSet()),
            syncStatus = if (extras.isDecoyMode) SyncStatus.UNLINKED else syncStatus,
            syncLogs = if (extras.isDecoyMode) emptyList() else syncLogs,
            authError = authError,
            isAuthenticating = isAuth,
            pendingUnlockAction = dialogs.pendingUnlockAction,
            activeEditorNote = dialogs.activeEditorNote,
            pendingBackupInspection = dialogs.pendingBackupInspection,
            showCategoryManager = dialogs.showCategoryManager,
            isGoogleSignedIn = !extras.isDecoyMode && googleAuth.uid != null,
            isGoogleSigningIn = googleAuth.isSigningIn,
            googleUserId = if (extras.isDecoyMode) null else googleAuth.uid,
            googleAccountEmail = if (extras.isDecoyMode) "" else googleAuth.email,
            notePinError = pinError,
            searchAllFolders = filters.searchResult.searchAllFolders,
            searchResult = filters.searchResult,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VaultUiState(),
    )

    private val updaterBundle = combine(
        _appUpdateState,
        _canInstallUpdates,
        _cachedUpdateBytes,
        _hasGithubToken,
    ) { update, canInstall, cachedBytes, hasToken ->
        UpdaterBundle(update, canInstall, cachedBytes, hasToken)
    }

    val uiState: StateFlow<VaultUiState> = combine(
        baseUiState,
        lanServer.state,
        updaterBundle,
    ) { base, lan, updater ->
        base.copy(
            lanServer = lan,
            updateState = updater.updateState,
            canInstallUpdates = updater.canInstallUpdates,
            cachedUpdateBytes = updater.cachedUpdateBytes,
            hasGithubToken = updater.hasGithubToken,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VaultUiState(),
    )

    init {
        refreshSyncBaselineStatus()
        observeRealTimeSearch()
    }

    private fun observeRealTimeSearch() {
        val queryInputs = combine(
            _searchQuery,
            _searchAllFolders,
            _selectedCategoryId,
            _isUnlocked,
            _isDecoyMode,
        ) { query, allFolders, catId, unlocked, decoy ->
            SearchQueryInputs(query, allFolders, catId, unlocked, decoy)
        }
        val dataInputs = combine(
            storage.encryptedNotesFlow,
            _decoyNotes,
            storage.categoriesFlow,
        ) { entities, decoyNotes, categories ->
            Triple(entities, decoyNotes, categories)
        }
        viewModelScope.launch {
            combine(queryInputs, dataInputs) { q, d -> q to d }
                .collectLatest { (q, d) ->
                    val (entities, decoyNotes, categories) = d
                    if (!q.unlocked || q.query.isBlank()) {
                        _searchResult.value = SearchExecutionResult.EMPTY.copy(
                            searchAllFolders = q.allFolders,
                        )
                        return@collectLatest
                    }
                    _searchResult.value = _searchResult.value.copy(
                        query = q.query.trim(),
                        searchAllFolders = q.allFolders,
                        isSearching = true,
                    )
                    delay(40L)
                    val activeCategories = if (q.isDecoyMode) buildDecoyCategories() else categories
                    val catNames = activeCategories.associate { it.id to it.name }
                    val result = if (q.isDecoyMode) {
                        val summariesById = decoyNotes.associate { it.id to buildDecoySummary(it) }
                        searchEngine.searchDecoyNotes(
                            query = q.query,
                            decoyNotes = decoyNotes,
                            summariesById = summariesById,
                            categoryNamesById = catNames,
                            selectedCategoryId = q.selectedCategoryId,
                            searchAllFolders = q.allFolders,
                        )
                    } else if (crypto.isUnlocked()) {
                        val summariesById = entities.associate { it.id to storage.buildSummary(it) }
                        searchEngine.searchEncryptedNotes(
                            query = q.query,
                            entities = entities,
                            summariesById = summariesById,
                            categoryNamesById = catNames,
                            selectedCategoryId = q.selectedCategoryId,
                            searchAllFolders = q.allFolders,
                        )
                    } else {
                        SearchExecutionResult.EMPTY.copy(searchAllFolders = q.allFolders)
                    }
                    _searchResult.value = result
                }
        }
    }

    private fun refreshSyncBaselineStatus() {
        _syncStatus.value = when {
            !cloudBackupService.isNetworkOnline() -> SyncStatus.OFFLINE
            cloudBackupService.isSignedIn() -> SyncStatus.SYNCED
            else -> SyncStatus.UNLINKED
        }
    }

    private fun isActiveEditorNoteLocked(): Boolean {
        return _currentScreen.value is VaultScreen.Editor &&
            _activeEditorNote.value?.let { it.lockMode != NoteLockMode.NONE } == true
    }

    private fun scheduleNoteAutoLock() {
        noteAutoLockJob?.cancel()
        if (!isActiveEditorNoteLocked()) return
        val option = uiState.value.prefs.noteLockTimeout
        if (option.timeoutMs > 0L) {
            noteAutoLockJob = viewModelScope.launch {
                delay(option.timeoutMs)
                closeAndRelockActiveNote("Locked note closed after 5 min of inactivity")
            }
        }
    }

    private fun cancelNoteAutoLock() {
        noteAutoLockJob?.cancel()
        noteAutoLockJob = null
        activeLockedNotePausedAt = 0L
        awaitingExternalPicker = false
        externalPickerStartedAt = 0L
    }

    /**
     * Grants a bounded, one-shot grace window when launching an in-flow system picker
     * (such as the Android Photo Picker or runtime permission dialog) so both ON_PAUSE
     * and ON_STOP do not prematurely close an open locked note or immediately lock the vault.
     */
    fun beginExternalPickerSession() {
        awaitingExternalPicker = true
        externalPickerStartedAt = System.currentTimeMillis()
    }

    fun endExternalPickerSession() {
        awaitingExternalPicker = false
        externalPickerStartedAt = 0L
        if (_isUnlocked.value && isActiveEditorNoteLocked()) {
            activeLockedNotePausedAt = 0L
            scheduleNoteAutoLock()
        }
    }

    private fun isExternalPickerSessionActive(now: Long = System.currentTimeMillis()): Boolean {
        return awaitingExternalPicker &&
            externalPickerStartedAt > 0L &&
            (now - externalPickerStartedAt) < EXTERNAL_PICKER_GRACE_MS
    }

    private fun closeAndRelockActiveNote(reason: String) {
        flushPendingDraftBeforeLock()
        cancelNoteAutoLock()
        _activeEditorNote.value = null
        _pendingUnlockAction.value = null
        _currentScreen.value = VaultScreen.Dashboard
        emitToast(reason)
    }

    fun updateActiveEditorDraft(draft: EditorDraftSnapshot?) {
        activeDraftSnapshot = draft
    }

    private fun flushPendingDraftBeforeLock() {
        val draft = activeDraftSnapshot ?: return
        activeDraftSnapshot = null
        if (!draft.isDirty || _isDecoyMode.value || !crypto.isUnlocked()) return
        val hasContent = draft.title.isNotBlank() || draft.body.isNotBlank() ||
            draft.images.isNotEmpty() || draft.reminder != null
        if (!hasContent) return
        if (draft.lockMode == NoteLockMode.CUSTOM_PIN && (draft.customPin?.length ?: 0) < 4) return

        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            runCatching {
                storage.saveNote(
                    id = draft.existingId?.takeIf { it.isNotBlank() },
                    title = draft.title,
                    body = draft.body,
                    categoryId = draft.categoryId,
                    isPinned = draft.isPinned,
                    lockMode = draft.lockMode,
                    customPin = draft.customPin,
                    existingCreatedAt = draft.existingCreatedAt,
                    images = draft.images,
                    reminder = draft.reminder,
                )
            }
        }
    }

    fun registerUserInteraction() {
        if (!_isUnlocked.value) return
        val option = uiState.value.prefs.autoLockOption
        autoLockJob?.cancel()
        if (option != AutoLockOption.IMMEDIATE && option.timeoutMs > 0L) {
            autoLockJob = viewModelScope.launch {
                delay(option.timeoutMs)
                lockVault("Auto-locked after ${option.label} of inactivity")
            }
        }
        if (isActiveEditorNoteLocked()) {
            scheduleNoteAutoLock()
        }
    }

    fun onAppPaused() {
        if (uiState.value.prefs.privacyBlurEnabled) {
            _isPrivacyObscured.value = true
        }
        val now = System.currentTimeMillis()
        if (backgroundTimestamp == 0L) {
            backgroundTimestamp = now
        }
        val pickerActive = isExternalPickerSessionActive(now)
        if (_isUnlocked.value && isActiveEditorNoteLocked()) {
            val noteTimeout = uiState.value.prefs.noteLockTimeout
            if (noteTimeout.lockOnAppClose && !pickerActive) {
                closeAndRelockActiveNote("Locked note closed when app moved to background")
            } else if (activeLockedNotePausedAt == 0L) {
                activeLockedNotePausedAt = now
            }
        }
        if (_isUnlocked.value && uiState.value.prefs.autoLockOption == AutoLockOption.IMMEDIATE && !pickerActive) {
            lockVault("Locked immediately on background")
        }
    }

    fun onAppResumed() {
        _isPrivacyObscured.value = false
        val now = System.currentTimeMillis()
        val bgElapsed = if (backgroundTimestamp > 0L) now - backgroundTimestamp else 0L
        backgroundTimestamp = 0L

        val hadPickerSession = awaitingExternalPicker
        val pickerElapsed = if (externalPickerStartedAt > 0L) now - externalPickerStartedAt else 0L
        val pickerExpired = hadPickerSession && pickerElapsed >= EXTERNAL_PICKER_GRACE_MS
        awaitingExternalPicker = false
        externalPickerStartedAt = 0L

        val timeout = uiState.value.prefs.autoLockOption.timeoutMs
        if (_isUnlocked.value && timeout > 0L && bgElapsed >= timeout) {
            lockVault("Session expired while in background")
        } else if (_isUnlocked.value && pickerExpired && uiState.value.prefs.autoLockOption == AutoLockOption.IMMEDIATE) {
            lockVault("Locked immediately on background")
        } else if (_isUnlocked.value) {
            if (isActiveEditorNoteLocked()) {
                val noteTimeout = uiState.value.prefs.noteLockTimeout
                if (pickerExpired && noteTimeout.lockOnAppClose) {
                    closeAndRelockActiveNote("Locked note closed when app moved to background")
                } else if (activeLockedNotePausedAt > 0L) {
                    val noteElapsed = now - activeLockedNotePausedAt
                    val noteTimeoutMs = noteTimeout.timeoutMs
                    if (noteTimeoutMs > 0L && noteElapsed >= noteTimeoutMs) {
                        closeAndRelockActiveNote("Locked note expired after 5 min")
                    } else {
                        activeLockedNotePausedAt = 0L
                        scheduleNoteAutoLock()
                    }
                }
            }
            registerUserInteraction()
        }
        refreshSyncBaselineStatus()
        refreshUpdaterStatus()
        lanServer.purgeExpiredAndPublish()
        if (_isUnlocked.value && !_isDecoyMode.value && crypto.isUnlocked()) {
            viewModelScope.launch {
                val purgedIds = storage.purgeExpiredTrash()
                if (purgedIds.isNotEmpty() && cloudBackupService.isSignedIn() && cloudBackupService.isNetworkOnline()) {
                    purgedIds.forEach { cloudBackupService.deleteRemoteNote(it) }
                }
            }
        }
    }

    fun initializeVault(masterPassword: String, confirmPassword: String) {
        if (masterPassword.length < 6) {
            _authError.value = "Master password must be at least 6 characters"
            return
        }
        if (masterPassword != confirmPassword) {
            _authError.value = "Passwords do not match"
            return
        }
        viewModelScope.launch {
            _isAuthenticating.value = true
            _authError.value = null
            val keyBytes = storage.initializeNewVault(masterPassword)
            val bioEnabled = preferences.current().biometricEnabled
            if (bioEnabled && biometricService.checkCapability().isAvailable) {
                biometricService.wrapSessionKey(keyBytes)
                _hasWrappedKey.value = true
            }
            keyBytes.fill(0)
            _isUnlocked.value = true
            lanServer.autoResumeIfEnabled()
            _isAuthenticating.value = false
            _currentScreen.value = VaultScreen.Dashboard
            registerUserInteraction()
            emitToast("Zero-knowledge vault initialized")
            if (cloudBackupService.isSignedIn() && preferences.current().autoSyncEnabled) {
                triggerCloudSync(silentIfUnchanged = true)
            }
        }
    }

    fun unlockWithPassword(masterPassword: String) {
        if (masterPassword.isBlank()) {
            _authError.value = "Enter your master password"
            return
        }
        viewModelScope.launch {
            _isAuthenticating.value = true
            _authError.value = null
            val ok = storage.unlockVault(masterPassword)
            if (ok) {
                _isAuthenticating.value = false
                _isDecoyMode.value = false
                val bioEnabled = preferences.current().biometricEnabled
                if (bioEnabled && biometricService.checkCapability().isAvailable) {
                    crypto.getSessionKeyCopy()?.let { copy ->
                        biometricService.wrapSessionKey(copy)
                        copy.fill(0)
                        _hasWrappedKey.value = true
                    }
                }
                _isUnlocked.value = true
                lanServer.autoResumeIfEnabled()
                _currentScreen.value = VaultScreen.Dashboard
                registerUserInteraction()
                storage.purgeExpiredTrash()
                val repaired = storage.repairZeroKeyEncryptedNotesIfNeeded()
                if (repaired > 0) {
                    emitToast("Recovered & re-encrypted $repaired note(s)")
                }
                if (cloudBackupService.isSignedIn() && preferences.current().autoSyncEnabled) {
                    triggerCloudSync(silentIfUnchanged = true)
                }
                maybeAutoCheckUpdatesOnUnlock()
            } else if (storage.verifyDuressPin(masterPassword)) {
                _isAuthenticating.value = false
                enterDecoyMode()
            } else {
                _isAuthenticating.value = false
                _authError.value = "Invalid master password. Key derivation rejected."
            }
        }
    }

    private fun enterDecoyMode() {
        searchEngine.purge()
        _searchQuery.value = ""
        _searchAllFolders.value = false
        _searchResult.value = SearchExecutionResult.EMPTY
        _decoyNotes.value = buildInitialDecoyNotes()
        _isDecoyMode.value = true
        _isUnlocked.value = true
        _currentScreen.value = VaultScreen.Dashboard
        registerUserInteraction()
    }

    fun unlockWithBiometrics(activity: FragmentActivity) {
        val cap = biometricService.checkCapability()
        if (!cap.isAvailable || !biometricService.hasWrappedSessionKey()) {
            _authError.value = cap.statusMessage
            return
        }
        biometricService.authenticate(
            activity = activity,
            title = "Unlock CipherVault",
            subtitle = "Confirm identity to decrypt in-memory vault key",
            onSuccess = {
                val unwrapped = biometricService.unwrapSessionKey()
                if (unwrapped != null) {
                    crypto.restoreSessionKey(unwrapped)
                    unwrapped.fill(0)
                    _authError.value = null
                    _isUnlocked.value = true
                    lanServer.autoResumeIfEnabled()
                    _currentScreen.value = VaultScreen.Dashboard
                    registerUserInteraction()
                    viewModelScope.launch {
                        val repaired = storage.repairZeroKeyEncryptedNotesIfNeeded()
                        if (repaired > 0) {
                            emitToast("Recovered & re-encrypted $repaired note(s)")
                        }
                        if (cloudBackupService.isSignedIn() && preferences.current().autoSyncEnabled) {
                            triggerCloudSync(silentIfUnchanged = true)
                        }
                        maybeAutoCheckUpdatesOnUnlock()
                    }
                } else {
                    _authError.value = "Biometric key invalid — please enter Master Password"
                }
            },
            onError = { msg ->
                _authError.value = msg
            },
        )
    }

    fun lockVault(reason: String? = null) {
        flushPendingDraftBeforeLock()
        autoLockJob?.cancel()
        cancelNoteAutoLock()
        lanServer.pauseForLock()
        searchEngine.purge()
        storage.lockVault()
        // Keep Google Sign-In active so automated encrypted backup resumes seamlessly on unlock
        _searchQuery.value = ""
        _searchAllFolders.value = false
        _searchResult.value = SearchExecutionResult.EMPTY
        _isDecoyMode.value = false
        _decoyNotes.value = emptyList()
        _selectedNoteIds.value = emptySet()
        _activeEditorNote.value = null
        _pendingUnlockAction.value = null
        _pendingBackupInspection.value = null
        _currentScreen.value = VaultScreen.Dashboard
        _isUnlocked.value = false
        _authError.value = null
        if (!reason.isNullOrBlank()) {
            emitToast(reason)
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        registerUserInteraction()
    }

    fun toggleSearchAllFolders() {
        _searchAllFolders.value = !_searchAllFolders.value
        registerUserInteraction()
    }

    fun setSearchAllFolders(enabled: Boolean) {
        _searchAllFolders.value = enabled
        registerUserInteraction()
    }

    fun selectCategory(categoryId: String?) {
        _selectedCategoryId.value = categoryId
        registerUserInteraction()
    }

    fun setSortOption(option: SortOption) {
        _sortOption.value = option
        registerUserInteraction()
    }

    fun toggleGridView() {
        viewModelScope.launch {
            storage.setGridView(!uiState.value.prefs.isGridView)
        }
    }

    fun setViewMode(mode: ViewMode) {
        registerUserInteraction()
        viewModelScope.launch {
            storage.setViewMode(mode)
        }
    }

    fun openNewNote() {
        openNewNoteInternal(startAsChecklist = false)
    }

    fun openNewChecklistNote() {
        openNewNoteInternal(startAsChecklist = true)
    }

    private fun openNewNoteInternal(startAsChecklist: Boolean) {
        registerUserInteraction()
        activeDraftSnapshot = null
        _activeEditorNote.value = null
        val isFromFavorites = _selectedCategoryId.value == FilterKeys.FAVORITES
        val defaultCat = _selectedCategoryId.value
            ?.takeUnless {
                it == FilterKeys.FAVORITES ||
                    it == FilterKeys.REMINDERS ||
                    it == FilterKeys.ATTACHMENTS ||
                    it == FilterKeys.ARCHIVE ||
                    it == FilterKeys.TRASH
            }
            ?: uiState.value.categories.firstOrNull()?.id
            ?: "cat_personal"
        _activeEditorNote.value = DecryptedNote(
            id = "",
            title = "",
            body = "",
            categoryId = defaultCat,
            isPinned = isFromFavorites,
            lockMode = NoteLockMode.NONE,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            ivBase64 = "",
            versionHash = "",
        )
        _currentScreen.value = VaultScreen.Editor(
            noteId = null,
            startAsChecklist = startAsChecklist,
        )
    }

    fun toggleNoteSelection(noteId: String) {
        registerUserInteraction()
        val current = _selectedNoteIds.value
        _selectedNoteIds.value = if (noteId in current) current - noteId else current + noteId
    }

    fun selectAllFiltered() {
        registerUserInteraction()
        val filteredIds = uiState.value.filteredNotes.map { it.id }.toSet()
        _selectedNoteIds.value = if (_selectedNoteIds.value.size == filteredIds.size) emptySet() else filteredIds
    }

    fun clearSelection() {
        _selectedNoteIds.value = emptySet()
    }

    fun bulkToggleFavorite() {
        val ids = _selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        registerUserInteraction()
        if (_isDecoyMode.value) {
            _decoyNotes.value = _decoyNotes.value.map { n ->
                if (n.id in ids) n.copy(isPinned = !n.isPinned, updatedAt = System.currentTimeMillis()) else n
            }
            _selectedNoteIds.value = emptySet()
            return
        }
        viewModelScope.launch {
            ids.forEach { storage.toggleNoteFavorite(it) }
            _selectedNoteIds.value = emptySet()
            emitToast("Updated star status for ${ids.size} note(s)")
            if (uiState.value.prefs.autoSyncEnabled && cloudBackupService.isSignedIn() && cloudBackupService.isNetworkOnline()) {
                triggerCloudSync(silentIfUnchanged = true)
            }
        }
    }

    fun bulkSetArchived(archived: Boolean) {
        val ids = _selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        setNotesArchived(ids, archived)
        _selectedNoteIds.value = emptySet()
    }

    fun setNotesArchived(ids: List<String>, archived: Boolean) {
        if (ids.isEmpty()) return
        registerUserInteraction()
        if (_isDecoyMode.value) {
            _decoyNotes.value = _decoyNotes.value.map { n ->
                if (n.id in ids) n.copy(isArchived = archived, trashedAt = 0L, updatedAt = System.currentTimeMillis()) else n
            }
            emitToast(if (archived) "Archived ${ids.size} note(s)" else "Unarchived ${ids.size} note(s)")
            return
        }
        viewModelScope.launch {
            storage.setNotesArchived(ids, archived)
            emitToast(if (archived) "Archived ${ids.size} note(s)" else "Moved ${ids.size} note(s) to Vault")
            if (uiState.value.prefs.autoSyncEnabled && cloudBackupService.isSignedIn() && cloudBackupService.isNetworkOnline()) {
                triggerCloudSync(silentIfUnchanged = true)
            }
        }
    }

    fun bulkTrash() {
        val ids = _selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        trashNotes(ids)
        _selectedNoteIds.value = emptySet()
    }

    fun trashNotes(ids: List<String>) {
        if (ids.isEmpty()) return
        registerUserInteraction()
        val now = System.currentTimeMillis()
        if (_isDecoyMode.value) {
            _decoyNotes.value = _decoyNotes.value.map { n ->
                if (n.id in ids) n.copy(trashedAt = now, isArchived = false, updatedAt = now) else n
            }
            emitToast("Moved ${ids.size} note(s) to Trash (30-day recovery)")
            return
        }
        viewModelScope.launch {
            ids.forEach { ReminderScheduler.cancelForNote(getApplication(), it) }
            storage.trashNotes(ids)
            if (_activeEditorNote.value?.id in ids) {
                activeDraftSnapshot = null
                cancelNoteAutoLock()
                _activeEditorNote.value = null
                _currentScreen.value = VaultScreen.Dashboard
            }
            emitToast("Moved ${ids.size} note(s) to Trash (30-day recovery)")
            if (uiState.value.prefs.autoSyncEnabled && cloudBackupService.isSignedIn() && cloudBackupService.isNetworkOnline()) {
                triggerCloudSync(silentIfUnchanged = true)
            }
        }
    }

    fun bulkRestore() {
        val ids = _selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        restoreNotes(ids)
        _selectedNoteIds.value = emptySet()
    }

    fun restoreNotes(ids: List<String>) {
        if (ids.isEmpty()) return
        registerUserInteraction()
        val now = System.currentTimeMillis()
        if (_isDecoyMode.value) {
            _decoyNotes.value = _decoyNotes.value.map { n ->
                if (n.id in ids) n.copy(trashedAt = 0L, isArchived = false, updatedAt = now) else n
            }
            emitToast("Restored ${ids.size} note(s)")
            return
        }
        viewModelScope.launch {
            storage.restoreNotes(ids)
            emitToast("Restored ${ids.size} note(s)")
            if (uiState.value.prefs.autoSyncEnabled && cloudBackupService.isSignedIn() && cloudBackupService.isNetworkOnline()) {
                triggerCloudSync(silentIfUnchanged = true)
            }
        }
    }

    fun bulkMoveCategory(categoryId: String) {
        val ids = _selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        registerUserInteraction()
        if (_isDecoyMode.value) {
            _decoyNotes.value = _decoyNotes.value.map { n ->
                if (n.id in ids) n.copy(categoryId = categoryId, updatedAt = System.currentTimeMillis()) else n
            }
            _selectedNoteIds.value = emptySet()
            return
        }
        viewModelScope.launch {
            storage.moveNotesCategory(ids, categoryId)
            _selectedNoteIds.value = emptySet()
            emitToast("Moved ${ids.size} note(s)")
            if (uiState.value.prefs.autoSyncEnabled && cloudBackupService.isSignedIn() && cloudBackupService.isNetworkOnline()) {
                triggerCloudSync(silentIfUnchanged = true)
            }
        }
    }

    fun bulkPermanentDelete() {
        val ids = _selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        permanentlyDeleteNotes(ids)
        _selectedNoteIds.value = emptySet()
    }

    fun permanentlyDeleteNotes(ids: List<String>) {
        if (ids.isEmpty()) return
        registerUserInteraction()
        if (_isDecoyMode.value) {
            _decoyNotes.value = _decoyNotes.value.filterNot { it.id in ids }
            emitToast("Permanently deleted ${ids.size} note(s)")
            return
        }
        viewModelScope.launch {
            ids.forEach { ReminderScheduler.cancelForNote(getApplication(), it) }
            storage.permanentlyDeleteNotes(ids)
            emitToast("Permanently deleted ${ids.size} note(s)")
            if (uiState.value.prefs.autoSyncEnabled && cloudBackupService.isSignedIn() && cloudBackupService.isNetworkOnline()) {
                ids.forEach { cloudBackupService.deleteRemoteNote(it) }
            }
        }
    }

    fun emptyTrash() {
        registerUserInteraction()
        if (_isDecoyMode.value) {
            _decoyNotes.value = _decoyNotes.value.filterNot { it.trashedAt > 0L }
            _selectedNoteIds.value = emptySet()
            emitToast("Trash emptied")
            return
        }
        viewModelScope.launch {
            val ids = storage.emptyTrash()
            ids.forEach { ReminderScheduler.cancelForNote(getApplication(), it) }
            _selectedNoteIds.value = emptySet()
            emitToast("Permanently deleted ${ids.size} note(s) from Trash")
            if (uiState.value.prefs.autoSyncEnabled && cloudBackupService.isSignedIn() && cloudBackupService.isNetworkOnline()) {
                ids.forEach { cloudBackupService.deleteRemoteNote(it) }
            }
        }
    }

    fun toggleLanServer(enable: Boolean) {
        registerUserInteraction()
        if (enable) {
            lanServer.start()
                .onSuccess { st -> emitToast("PC Web Access live at ${st.url}") }
                .onFailure { err -> emitToast(err.message ?: "Unable to start PC Web Access") }
        } else {
            lanServer.stop()
            emitToast("PC Web Access stopped")
        }
    }

    fun approveLanLogin(requestId: String) {
        registerUserInteraction()
        lanServer.approveLogin(requestId)
        emitToast("PC login approved (auto-logout after 7 days unopened)")
    }

    fun denyLanLogin(requestId: String) {
        registerUserInteraction()
        lanServer.denyLogin(requestId)
        emitToast("PC login request denied")
    }

    fun revokeLanSession(sessionId: String) {
        registerUserInteraction()
        lanServer.revokeSession(sessionId)
        emitToast("PC session logged out")
    }

    fun revokeAllLanSessions() {
        registerUserInteraction()
        lanServer.revokeAllSessions()
        emitToast("All PC sessions logged out")
    }

    fun rotateLanPin() {
        registerUserInteraction()
        lanServer.rotatePairingPin()
        emitToast("Generated new 6-digit pairing PIN")
    }

    fun toggleFavorite(noteId: String) {
        registerUserInteraction()
        if (_isDecoyMode.value) {
            _decoyNotes.value = _decoyNotes.value.map { n ->
                if (n.id == noteId) n.copy(isPinned = !n.isPinned, updatedAt = System.currentTimeMillis()) else n
            }
            return
        }
        viewModelScope.launch {
            val updated = storage.toggleNoteFavorite(noteId) ?: return@launch
            if (uiState.value.prefs.autoSyncEnabled && cloudBackupService.isSignedIn() && cloudBackupService.isNetworkOnline()) {
                cloudBackupService.pushNote(updated)
            }
        }
    }

    fun requestOpenNote(note: NoteSummary) {
        registerUserInteraction()
        if (_isDecoyMode.value) {
            val decoy = _decoyNotes.value.firstOrNull { it.id == note.id } ?: return
            activeDraftSnapshot = null
            _activeEditorNote.value = decoy
            _currentScreen.value = VaultScreen.Editor(decoy.id, null)
            return
        }
        when (note.lockMode) {
            NoteLockMode.NONE -> openDecryptedNote(note.id, null)
            NoteLockMode.MASTER_KEY, NoteLockMode.CUSTOM_PIN -> {
                _notePinError.value = null
                _pendingUnlockAction.value = PendingUnlockAction.OpenNote(note)
            }
        }
    }

    fun requestExportBackup() {
        registerUserInteraction()
        if (_isDecoyMode.value) {
            emitToast("Export disabled in decoy session")
            return
        }
        _notePinError.value = null
        _pendingUnlockAction.value = PendingUnlockAction.ExportBackup
    }

    fun confirmUnlockPendingAction(secret: String) {
        val action = _pendingUnlockAction.value ?: return
        viewModelScope.launch {
            _notePinError.value = null
            when (action) {
                is PendingUnlockAction.OpenNote -> {
                    when (action.note.lockMode) {
                        NoteLockMode.MASTER_KEY -> {
                            val ok = storage.verifyMasterPassword(secret)
                            if (ok) {
                                _pendingUnlockAction.value = null
                                openDecryptedNote(action.note.id, null)
                            } else {
                                _notePinError.value = "Master password mismatch"
                            }
                        }
                        NoteLockMode.CUSTOM_PIN -> {
                            val res = storage.decryptNote(action.note.id, secret)
                            res.onSuccess { decrypted ->
                                activeDraftSnapshot = null
                                _pendingUnlockAction.value = null
                                _activeEditorNote.value = decrypted
                                _currentScreen.value = VaultScreen.Editor(decrypted.id, secret)
                                scheduleNoteAutoLock()
                            }.onFailure {
                                _notePinError.value = "Incorrect note PIN (AES-GCM auth failed)"
                            }
                        }
                        NoteLockMode.NONE -> {
                            _pendingUnlockAction.value = null
                            openDecryptedNote(action.note.id, null)
                        }
                    }
                }
                is PendingUnlockAction.ReplaceBackup -> {
                    val ok = storage.verifyMasterPassword(secret)
                    if (ok) {
                        backupService.restoreReplace(action.inspection.rawJson)
                        _pendingUnlockAction.value = null
                        _pendingBackupInspection.value = null
                        emitToast("Vault replaced with ${action.inspection.noteCount} notes")
                        if (cloudBackupService.isSignedIn() && preferences.current().autoSyncEnabled) {
                            triggerCloudSync(silentIfUnchanged = true)
                        }
                    } else {
                        _notePinError.value = "Master password verification failed"
                    }
                }
                is PendingUnlockAction.ExportBackup -> {
                    val ok = storage.verifyMasterPassword(secret)
                    if (ok) {
                        _pendingUnlockAction.value = null
                        _exportApprovedEvents.tryEmit(Unit)
                    } else {
                        _notePinError.value = "Master password verification failed"
                    }
                }
            }
        }
    }

    fun dismissPendingUnlock() {
        _pendingUnlockAction.value = null
        _notePinError.value = null
    }

    private fun openDecryptedNote(noteId: String, pin: String?) {
        viewModelScope.launch {
            storage.decryptNote(noteId, pin)
                .onSuccess { decrypted ->
                    activeDraftSnapshot = null
                    _activeEditorNote.value = decrypted
                    _currentScreen.value = VaultScreen.Editor(decrypted.id, pin)
                    scheduleNoteAutoLock()
                }
                .onFailure {
                    emitToast(it.message ?: "Failed to decrypt note")
                }
        }
    }

    fun saveNote(
        existingId: String?,
        title: String,
        body: String,
        categoryId: String,
        isPinned: Boolean,
        lockMode: NoteLockMode,
        customPin: String?,
        existingCreatedAt: Long?,
        images: List<NoteImageAttachment> = emptyList(),
        reminder: NoteReminderConfig? = null,
    ) {
        if (_isDecoyMode.value) {
            val now = System.currentTimeMillis()
            val id = existingId?.takeIf { it.isNotBlank() } ?: "decoy_${java.util.UUID.randomUUID().toString().take(8)}"
            val next = DecryptedNote(
                id = id,
                title = title.trim().ifEmpty { "Untitled Note" },
                body = body,
                categoryId = categoryId,
                isPinned = isPinned,
                lockMode = NoteLockMode.NONE,
                createdAt = existingCreatedAt ?: now,
                updatedAt = now,
                ivBase64 = "DECOY001",
                versionHash = crypto.sha256Hex("$id:$now"),
                images = images,
                reminder = reminder,
            )
            _decoyNotes.value = _decoyNotes.value.filterNot { it.id == id } + next
            activeDraftSnapshot = null
            _activeEditorNote.value = null
            _currentScreen.value = VaultScreen.Dashboard
            emitToast("Note saved")
            return
        }
        viewModelScope.launch {
            runCatching {
                storage.saveNote(
                    id = existingId?.takeIf { it.isNotBlank() },
                    title = title,
                    body = body,
                    categoryId = categoryId,
                    isPinned = isPinned,
                    lockMode = lockMode,
                    customPin = customPin,
                    existingCreatedAt = existingCreatedAt,
                    images = images,
                    reminder = reminder,
                )
            }.onSuccess { savedEntity ->
                val reminderLabel = if (lockMode == NoteLockMode.NONE) {
                    title.trim().ifEmpty { "Encrypted note" }
                } else {
                    "Protected note"
                }
                ReminderScheduler.scheduleForNote(getApplication(), savedEntity.id, reminderLabel, reminder)
                activeDraftSnapshot = null
                cancelNoteAutoLock()
                _activeEditorNote.value = null
                _currentScreen.value = VaultScreen.Dashboard
                emitToast("Encrypted & saved locally (AES-256-GCM)")
                if (uiState.value.prefs.autoSyncEnabled && cloudBackupService.isSignedIn()) {
                    if (cloudBackupService.isNetworkOnline()) {
                        _syncStatus.value = SyncStatus.SYNCING
                        cloudBackupService.pushNote(savedEntity)
                            .onSuccess {
                                _syncStatus.value = SyncStatus.SYNCED
                                storage.preferences.setDriveMetadata(
                                    email = cloudBackupService.currentUserEmail().ifBlank { "Google Cloud Vault" },
                                    fileId = "firestore:vault_backups/latest",
                                    lastSyncedAt = System.currentTimeMillis(),
                                )
                            }
                            .onFailure {
                                _syncStatus.value = SyncStatus.ERROR
                            }
                    } else {
                        _syncStatus.value = SyncStatus.OFFLINE
                    }
                }
            }.onFailure {
                emitToast(it.message ?: "Unable to encrypt note")
            }
        }
    }

    suspend fun saveNoteDraftSilent(
        existingId: String?,
        title: String,
        body: String,
        categoryId: String,
        isPinned: Boolean,
        lockMode: NoteLockMode,
        customPin: String?,
        existingCreatedAt: Long?,
        images: List<NoteImageAttachment>,
        reminder: NoteReminderConfig?,
    ): String? {
        if (_isDecoyMode.value || !crypto.isUnlocked()) return existingId
        if (lockMode == NoteLockMode.CUSTOM_PIN && (customPin?.length ?: 0) < 4) return existingId
        return runCatching {
            val savedEntity = storage.saveNote(
                id = existingId?.takeIf { it.isNotBlank() },
                title = title,
                body = body,
                categoryId = categoryId,
                isPinned = isPinned,
                lockMode = lockMode,
                customPin = customPin,
                existingCreatedAt = existingCreatedAt,
                images = images,
                reminder = reminder,
            )
            val reminderLabel = if (lockMode == NoteLockMode.NONE) {
                title.trim().ifEmpty { "Encrypted note" }
            } else {
                "Protected note"
            }
            ReminderScheduler.scheduleForNote(getApplication(), savedEntity.id, reminderLabel, reminder)
            if (uiState.value.prefs.autoSyncEnabled && cloudBackupService.isSignedIn() && cloudBackupService.isNetworkOnline()) {
                cloudBackupService.pushNote(savedEntity)
            }
            savedEntity.id
        }.getOrNull()
    }

    fun deleteNote(noteId: String) {
        trashNotes(listOf(noteId))
    }

    fun insertSampleGuideNote() {
        viewModelScope.launch {
            storage.createSampleSecurityGuideNote()
            emitToast("Encrypted welcome note created")
            if (uiState.value.prefs.autoSyncEnabled && cloudBackupService.isSignedIn() && cloudBackupService.isNetworkOnline()) {
                triggerCloudSync(silentIfUnchanged = true)
            }
        }
    }

    fun navigateToDashboard() {
        activeDraftSnapshot = null
        cancelNoteAutoLock()
        registerUserInteraction()
        _activeEditorNote.value = null
        _currentScreen.value = VaultScreen.Dashboard
    }

    fun navigateToSettings() {
        registerUserInteraction()
        _currentScreen.value = VaultScreen.Settings
    }

    fun navigateToUpdater() {
        registerUserInteraction()
        refreshUpdaterStatus()
        _currentScreen.value = VaultScreen.Updater
    }

    fun setCategoryManagerVisible(visible: Boolean) {
        _showCategoryManager.value = visible
    }

    fun upsertCategory(id: String?, name: String, colorHex: Long) {
        viewModelScope.launch {
            val saved = storage.upsertCategory(id, name, colorHex)
            emitToast(if (id == null) "Category created" else "Category updated")
            if (saved != null && uiState.value.prefs.autoSyncEnabled && cloudBackupService.isSignedIn() && cloudBackupService.isNetworkOnline()) {
                cloudBackupService.pushCategory(saved)
            }
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            if (_selectedCategoryId.value == categoryId) {
                _selectedCategoryId.value = null
            }
            storage.deleteCategory(categoryId)
            emitToast("Category removed; notes reassigned")
            if (uiState.value.prefs.autoSyncEnabled && cloudBackupService.isSignedIn() && cloudBackupService.isNetworkOnline()) {
                cloudBackupService.deleteRemoteCategory(categoryId)
            }
        }
    }

    fun setAutoLockOption(option: AutoLockOption) {
        viewModelScope.launch {
            storage.setAutoLockOption(option)
            registerUserInteraction()
            emitToast("Auto-lock set to ${option.label}")
        }
    }

    fun setNoteLockTimeout(option: NoteLockTimeout) {
        viewModelScope.launch {
            storage.setNoteLockTimeout(option)
            scheduleNoteAutoLock()
            emitToast("Locked note timeout set to ${option.label}")
        }
    }

    fun setPrivacyBlur(enabled: Boolean) {
        viewModelScope.launch {
            storage.setPrivacyBlur(enabled)
        }
    }

    fun setFlagSecure(enabled: Boolean) {
        viewModelScope.launch {
            storage.setFlagSecure(enabled)
            emitToast(
                if (enabled) {
                    "FLAG_SECURE enabled — screenshots & remote casts blocked"
                } else {
                    "Screenshot & remote cast blocking disabled"
                },
            )
        }
    }

    fun changeMasterPassword(
        currentPassword: String,
        newPassword: String,
        onResult: (String?) -> Unit,
    ) {
        viewModelScope.launch {
            storage.changeMasterPassword(currentPassword, newPassword)
                .onSuccess { newKeyBytes ->
                    val bioEnabled = preferences.current().biometricEnabled
                    if (bioEnabled && biometricService.checkCapability().isAvailable) {
                        biometricService.wrapSessionKey(newKeyBytes)
                        _hasWrappedKey.value = true
                    }
                    newKeyBytes.fill(0)
                    emitToast("Master Password changed & vault re-encrypted")
                    onResult(null)
                    if (cloudBackupService.isSignedIn() && preferences.current().autoSyncEnabled && cloudBackupService.isNetworkOnline()) {
                        triggerCloudSync(silentIfUnchanged = true)
                    }
                }
                .onFailure { err ->
                    onResult(err.message ?: "Unable to rotate Master Password")
                }
        }
    }

    fun setDuressPin(pin: String) {
        viewModelScope.launch {
            runCatching { storage.setDuressPin(pin) }
                .onSuccess { emitToast("Duress / decoy PIN configured") }
                .onFailure { emitToast(it.message ?: "Invalid duress PIN") }
        }
    }

    fun clearDuressPin() {
        viewModelScope.launch {
            storage.clearDuressPin()
            emitToast("Duress PIN removed")
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            storage.setBiometricEnabled(enabled)
            if (enabled) {
                crypto.getSessionKeyCopy()?.let { keyBytes ->
                    val ok = biometricService.wrapSessionKey(keyBytes)
                    keyBytes.fill(0)
                    _hasWrappedKey.value = ok
                    emitToast(if (ok) "Biometric unlock enabled" else "Could not bind biometric key")
                }
            } else {
                biometricService.clearWrappedSessionKey()
                _hasWrappedKey.value = false
                emitToast("Biometric unlock disabled")
            }
        }
    }

    fun setAutoSync(enabled: Boolean) {
        viewModelScope.launch {
            storage.setAutoSync(enabled)
        }
    }

    private fun refreshUpdaterStatus() {
        _canInstallUpdates.value = appUpdaterService.canInstallPackages()
        _cachedUpdateBytes.value = appUpdaterService.cachedApksSizeBytes()
        _hasGithubToken.value = appUpdaterService.hasGithubToken()
    }

    private fun maybeAutoCheckUpdatesOnUnlock() {
        if (hasAutoCheckedUpdatesThisSession || _isDecoyMode.value) return
        viewModelScope.launch {
            val prefs = preferences.current()
            if (prefs.autoCheckUpdates && cloudBackupService.isNetworkOnline()) {
                hasAutoCheckedUpdatesThisSession = true
                checkGitHubReleases(
                    repoInput = prefs.githubRepoSlug,
                    includePreReleases = prefs.includePreReleases,
                    silentIfUpToDate = true,
                )
            }
        }
    }

    fun checkGitHubReleases(
        repoInput: String = uiState.value.prefs.githubRepoSlug,
        includePreReleases: Boolean = uiState.value.prefs.includePreReleases,
        silentIfUpToDate: Boolean = false,
    ) {
        val parsed = AppUpdaterService.parseGitHubRepo(repoInput)
        if (parsed == null) {
            if (!silentIfUpToDate) {
                _appUpdateState.value = AppUpdateState.Error(
                    "Enter a valid GitHub repo (owner/repo, e.g. ganesh00030/CipherVault).",
                )
            }
            return
        }
        val normalizedSlug = "${parsed.first}/${parsed.second}"
        registerUserInteraction()
        viewModelScope.launch {
            storage.setGithubRepoSlug(normalizedSlug)
            if (!silentIfUpToDate) {
                _appUpdateState.value = AppUpdateState.Checking
            }
            val result = appUpdaterService.checkGitHubReleases(normalizedSlug, includePreReleases)
            if (result !is AppUpdateState.Error) {
                storage.setLastUpdateCheckAt(System.currentTimeMillis())
            }
            if (!silentIfUpToDate || result is AppUpdateState.UpdateAvailable) {
                _appUpdateState.value = result
            }
            if (result is AppUpdateState.UpdateAvailable) {
                emitToast("Update v${result.versionName} available on GitHub")
            } else if (!silentIfUpToDate && result is AppUpdateState.UpToDate) {
                emitToast("CipherVault is up to date")
            }
            refreshUpdaterStatus()
        }
    }

    fun saveGithubRepoSlug(repoInput: String) {
        val parsed = AppUpdaterService.parseGitHubRepo(repoInput)
        if (parsed == null) {
            emitToast("Invalid repo format — use owner/repo")
            return
        }
        val normalizedSlug = "${parsed.first}/${parsed.second}"
        viewModelScope.launch {
            storage.setGithubRepoSlug(normalizedSlug)
            emitToast("Saved GitHub repo: $normalizedSlug")
        }
    }

    fun saveGithubToken(rawToken: String) {
        val trimmed = rawToken.trim()
        if (trimmed.isEmpty()) {
            emitToast("Paste a GitHub Personal Access Token first")
            return
        }
        val saved = appUpdaterService.saveGithubToken(trimmed)
        refreshUpdaterStatus()
        emitToast(if (saved) "GitHub token encrypted and saved" else "Unable to save GitHub token")
    }

    fun clearGithubToken() {
        appUpdaterService.clearGithubToken()
        refreshUpdaterStatus()
        emitToast("Cleared saved GitHub token")
    }

    fun setIncludePreReleases(enabled: Boolean) {
        viewModelScope.launch {
            storage.setIncludePreReleases(enabled)
            emitToast(if (enabled) "Pre-releases included" else "Stable releases only")
        }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch {
            storage.setAutoCheckUpdates(enabled)
            emitToast(if (enabled) "Auto-check on unlock enabled" else "Auto-check disabled")
        }
    }

    fun checkUpdateFromUrl(rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            _appUpdateState.value = AppUpdateState.Error("Enter an https:// update.json or .apk URL first.")
            return
        }
        registerUserInteraction()
        viewModelScope.launch {
            storage.setUpdateSourceUrl(trimmed)
            _appUpdateState.value = AppUpdateState.Checking
            val result = appUpdaterService.checkOrDownloadFromUrl(trimmed) { percent, downloaded, total ->
                _appUpdateState.value = AppUpdateState.Downloading(percent, downloaded, total)
            }
            _appUpdateState.value = result
            refreshUpdaterStatus()
        }
    }

    fun downloadUpdateApk(apkUrl: String) {
        registerUserInteraction()
        viewModelScope.launch {
            _appUpdateState.value = AppUpdateState.Downloading(0, 0L, -1L)
            val result = appUpdaterService.downloadAndVerifyApk(apkUrl) { percent, downloaded, total ->
                _appUpdateState.value = AppUpdateState.Downloading(percent, downloaded, total)
            }
            _appUpdateState.value = result
            refreshUpdaterStatus()
            if (result is AppUpdateState.ReadyToInstall) {
                emitToast("Update v${result.versionName} verified — ready to install")
            }
        }
    }

    fun cancelUpdateDownload() {
        appUpdaterService.cancelActiveDownload()
        _appUpdateState.value = AppUpdateState.Idle
        refreshUpdaterStatus()
        emitToast("Update download cancelled")
    }

    fun clearUpdateCache() {
        appUpdaterService.clearCachedApks()
        if (_appUpdateState.value is AppUpdateState.ReadyToInstall) {
            _appUpdateState.value = AppUpdateState.Idle
        }
        refreshUpdaterStatus()
        emitToast("Cleared cached update APK files")
    }

    fun openInstallPermissionSettings() {
        val opened = appUpdaterService.openInstallUnknownAppsSettings()
        if (!opened) {
            emitToast("Open Android Settings → Apps → CipherVault → Install unknown apps")
        }
    }

    fun stageLocalApkUpdate(uri: android.net.Uri) {
        registerUserInteraction()
        viewModelScope.launch {
            _appUpdateState.value = AppUpdateState.Downloading(-1, 0L, -1L)
            val result = appUpdaterService.stageAndVerifyLocalApk(uri)
            _appUpdateState.value = result
            refreshUpdaterStatus()
            if (result is AppUpdateState.ReadyToInstall) {
                emitToast("APK verified (v${result.versionName}) — tap Install Update")
            }
        }
    }

    fun installStagedUpdate(apkPath: String) {
        registerUserInteraction()
        when (val result = appUpdaterService.launchInstaller(apkPath)) {
            AppUpdaterService.InstallLaunchResult.Launched -> {
                emitToast("Opening Android package installer…")
            }
            AppUpdaterService.InstallLaunchResult.PermissionRequired -> {
                emitToast("Allow 'Install unknown apps' for CipherVault, then tap Install Update again")
            }
            is AppUpdaterService.InstallLaunchResult.Error -> {
                _appUpdateState.value = AppUpdateState.Error(result.message)
                emitToast(result.message)
            }
        }
    }

    fun setGoogleSigningIn(signingIn: Boolean) {
        _isGoogleSigningIn.value = signingIn
    }

    fun onGoogleAuthStateChanged(uid: String?, email: String) {
        val previousUid = _googleUserId.value
        _googleUserId.value = uid
        _googleAccountEmail.value = email
        _isGoogleSigningIn.value = false

        if (uid == null) {
            lastAutoSyncedUid = null
            _syncStatus.value = if (cloudBackupService.isNetworkOnline()) SyncStatus.UNLINKED else SyncStatus.OFFLINE
            return
        }

        if (uid != previousUid) {
            viewModelScope.launch {
                storage.preferences.setDriveMetadata(
                    email = email.ifBlank { "Google Cloud Vault" },
                    fileId = "firestore:vault_backups/latest",
                    lastSyncedAt = preferences.current().lastSyncedAt,
                )
            }
        }

        if (uid != lastAutoSyncedUid) {
            lastAutoSyncedUid = uid
            viewModelScope.launch {
                val p = preferences.current()
                if (p.isVaultInitialized && p.autoSyncEnabled && cloudBackupService.isNetworkOnline()) {
                    triggerCloudSync(silentIfUnchanged = true)
                } else {
                    refreshSyncBaselineStatus()
                }
            }
        } else {
            refreshSyncBaselineStatus()
        }
    }

    fun onGoogleSignOutCompleted() {
        viewModelScope.launch {
            lastAutoSyncedUid = null
            _googleUserId.value = null
            _googleAccountEmail.value = ""
            storage.preferences.clearDriveMetadata()
            storage.logSyncEvent("GOOGLE_SIGN_OUT", "OK", "Disconnected Google cloud backup")
            _syncStatus.value = if (cloudBackupService.isNetworkOnline()) SyncStatus.UNLINKED else SyncStatus.OFFLINE
            emitToast("Signed out of Google backup")
        }
    }

    fun triggerCloudSync(silentIfUnchanged: Boolean = false) {
        viewModelScope.launch {
            _syncStatus.value = SyncStatus.SYNCING
            val outcome = cloudBackupService.syncVaultNow()
            _syncStatus.value = outcome.status
            if (outcome.status == SyncStatus.SYNCED && crypto.isUnlocked()) {
                val repaired = storage.repairZeroKeyEncryptedNotesIfNeeded()
                if (repaired > 0) {
                    emitToast("Recovered & re-encrypted $repaired note(s)")
                    cloudBackupService.syncVaultNow()
                }
            }
            if (!silentIfUnchanged || outcome.status == SyncStatus.ERROR) {
                emitToast(outcome.message)
            }
        }
    }

    suspend fun generateExportBackupJson(): String {
        val json = backupService.exportEncryptedEnvelopeJson()
        storage.logSyncEvent("LOCAL_BACKUP_EXPORT", "OK", "Exported ${backupService.buildTimestampedFileName()}")
        return json
    }

    fun inspectImportedBackup(rawJson: String, fileName: String) {
        viewModelScope.launch {
            backupService.inspectBackup(rawJson, fileName)
                .onSuccess { inspection ->
                    _pendingBackupInspection.value = inspection
                }
                .onFailure {
                    emitToast("Invalid encrypted backup file: ${it.message}")
                }
        }
    }

    fun dismissBackupInspection() {
        _pendingBackupInspection.value = null
    }

    fun restoreBackupMerge(inspection: BackupInspection) {
        viewModelScope.launch {
            val summary = backupService.restoreMerge(inspection.rawJson)
            _pendingBackupInspection.value = null
            emitToast("Merged: +${summary.addedNotes} new, ${summary.updatedNotes} updated")
            if (cloudBackupService.isSignedIn() && preferences.current().autoSyncEnabled) {
                triggerCloudSync(silentIfUnchanged = true)
            }
        }
    }

    fun requestRestoreBackupReplace(inspection: BackupInspection) {
        _notePinError.value = null
        _pendingUnlockAction.value = PendingUnlockAction.ReplaceBackup(inspection)
    }

    fun wipeLocalVault() {
        viewModelScope.launch {
            autoLockJob?.cancel()
            cancelNoteAutoLock()
            lanServer.stop()
            ReminderScheduler.clearAll(getApplication())
            biometricService.clearWrappedSessionKey()
            appUpdaterService.clearGithubToken()
            searchEngine.purge()
            storage.wipeLocalVault()
            _searchQuery.value = ""
            _searchAllFolders.value = false
            _searchResult.value = SearchExecutionResult.EMPTY
            _hasWrappedKey.value = false
            _hasGithubToken.value = false
            _isUnlocked.value = false
            _currentScreen.value = VaultScreen.Dashboard
            _activeEditorNote.value = null
            _pendingUnlockAction.value = null
            _pendingBackupInspection.value = null
            refreshSyncBaselineStatus()
            emitToast("Local vault completely wiped")
        }
    }

    fun emitToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    override fun onCleared() {
        super.onCleared()
        cancelNoteAutoLock()
        lanServer.pauseForLock()
        searchEngine.purge()
        crypto.lockAndPurge()
    }

    private data class FilterParams(
        val categoryId: String?,
        val query: String,
        val sortOption: SortOption,
        val unlocked: Boolean,
        val searchResult: SearchExecutionResult,
    )

    private data class SearchQueryInputs(
        val query: String,
        val allFolders: Boolean,
        val selectedCategoryId: String?,
        val unlocked: Boolean,
        val isDecoyMode: Boolean,
    )

    private data class DialogParams(
        val pendingUnlockAction: PendingUnlockAction?,
        val activeEditorNote: DecryptedNote?,
        val pendingBackupInspection: BackupInspection?,
        val showCategoryManager: Boolean,
    )

    private data class GoogleAuthParams(
        val uid: String?,
        val email: String,
        val isSigningIn: Boolean,
    )

    private data class WorkspaceExtrasParams(
        val selectedNoteIds: Set<String>,
        val isDecoyMode: Boolean,
        val decoyNotes: List<DecryptedNote>,
    )

    private fun buildDecoyCategories(): List<CategoryItem> = listOf(
        CategoryItem("cat_personal", "Personal", 0xFF06B6D4L, isDefault = true),
        CategoryItem("cat_work", "Errands", 0xFFF59E0BL, isDefault = true),
    )

    private fun buildInitialDecoyNotes(): List<DecryptedNote> {
        val now = System.currentTimeMillis()
        return listOf(
            DecryptedNote(
                id = "decoy_1",
                title = "Weekend Grocery List",
                body = "- [x] Oat milk & espresso beans\n- [ ] Sourdough bread\n- [ ] Olive oil & cherry tomatoes",
                categoryId = "cat_work",
                isPinned = true,
                lockMode = NoteLockMode.NONE,
                createdAt = now - 86_400_000L,
                updatedAt = now - 3_600_000L,
                ivBase64 = "DECOY7F2",
                versionHash = "DECOY7F2A19C",
            ),
            DecryptedNote(
                id = "decoy_2",
                title = "Book & Podcast Queue",
                body = "# Reading List\n- Designing Data-Intensive Applications\n- Clean Architecture\n- Deep Work",
                categoryId = "cat_personal",
                isPinned = false,
                lockMode = NoteLockMode.NONE,
                createdAt = now - 172_800_000L,
                updatedAt = now - 43_200_000L,
                ivBase64 = "DECOY9A1",
                versionHash = "DECOY9A1B40E",
            ),
        )
    }

    private fun buildDecoySummary(note: DecryptedNote): NoteSummary {
        val checklistRegex = Regex("^\\s*- \\[( |x|X)] ", RegexOption.MULTILINE)
        val matches = checklistRegex.findAll(note.body).toList()
        val done = matches.count { it.value.contains("x", ignoreCase = true) }
        val words = note.body.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
        return NoteSummary(
            id = note.id,
            title = note.title,
            preview = note.body.replace(Regex("[#*`>\\[\\]]"), "").trim().take(180),
            categoryId = note.categoryId,
            isPinned = note.isPinned,
            lockMode = NoteLockMode.NONE,
            updatedAt = note.updatedAt,
            createdAt = note.createdAt,
            ivPreview = note.ivBase64,
            versionHash = note.versionHash,
            wordCount = words,
            charCount = note.body.length,
            checklistTotal = matches.size,
            checklistDone = done,
            isTitleMasked = false,
            imageCount = note.images.size,
            reminder = note.reminder,
            isArchived = note.isArchived,
            trashedAt = note.trashedAt,
        )
    }

    private data class UpdaterBundle(
        val updateState: AppUpdateState,
        val canInstallUpdates: Boolean,
        val cachedUpdateBytes: Long,
        val hasGithubToken: Boolean,
    )

    companion object {
        internal const val EXTERNAL_PICKER_GRACE_MS = 2 * 60_000L
    }
}
