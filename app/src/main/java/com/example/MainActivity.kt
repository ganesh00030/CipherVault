package com.example

import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.VaultScreen
import com.example.services.attemptAutoSignIn
import com.example.services.onGoogleSignInClicked
import com.example.services.performGoogleSignOut
import com.example.ui.components.BackupInspectionDialog
import com.example.ui.components.PendingUnlockDialog
import com.example.ui.components.PrivacyBlurOverlay
import com.example.ui.screens.CategoryManagerSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.NoteEditorScreen
import com.example.ui.screens.SettingsSecurityScreen
import com.example.ui.screens.UpdaterSettingsScreen
import com.example.ui.screens.VaultLockScreen
import com.example.ui.theme.CipherVaultTheme
import com.example.ui.theme.CyberSlateElevated
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VaultCrimson
import com.example.ui.theme.VaultEmerald
import com.example.ui.viewmodel.VaultViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        setContent {
            val viewModel: VaultViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()
            val lifecycleOwner = LocalLifecycleOwner.current
            val credentialManager = remember { CredentialManager.create(this@MainActivity) }

            val triggerGoogleSignIn: () -> Unit = {
                viewModel.setGoogleSigningIn(true)
                onGoogleSignInClicked(
                    context = this@MainActivity,
                    credentialManager = credentialManager,
                    scope = scope,
                    onAuthSuccess = { uid, email ->
                        viewModel.onGoogleAuthStateChanged(uid, email)
                        viewModel.emitToast("Google auto-backup enabled")
                    },
                    onAuthError = { msg ->
                        viewModel.setGoogleSigningIn(false)
                        viewModel.emitToast(msg)
                    },
                    onAuthCancelled = {
                        viewModel.setGoogleSigningIn(false)
                    },
                )
            }

            val triggerGoogleSignOut: () -> Unit = {
                performGoogleSignOut(
                    credentialManager = credentialManager,
                    scope = scope,
                    onSignOutComplete = {
                        viewModel.onGoogleSignOutCompleted()
                    },
                )
            }

            // Keep ViewModel synced with Firebase Auth state
            DisposableEffect(Unit) {
                val auth = runCatching {
                    if (FirebaseApp.getApps(this@MainActivity).isEmpty()) {
                        FirebaseApp.initializeApp(this@MainActivity)
                    }
                    if (FirebaseApp.getApps(this@MainActivity).isNotEmpty()) Firebase.auth else null
                }.getOrNull()
                val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                    val user = firebaseAuth.currentUser
                    viewModel.onGoogleAuthStateChanged(user?.uid, user?.email.orEmpty())
                }
                auth?.addAuthStateListener(listener)
                onDispose {
                    auth?.removeAuthStateListener(listener)
                }
            }

            // Attempt silent Google Sign-In on startup (zero manual setup)
            LaunchedEffect(Unit) {
                attemptAutoSignIn(
                    context = this@MainActivity,
                    credentialManager = credentialManager,
                    scope = scope,
                    onAuthSuccess = { uid, email ->
                        viewModel.onGoogleAuthStateChanged(uid, email)
                    },
                    onUnauthenticated = {
                        viewModel.onGoogleAuthStateChanged(null, "")
                    },
                )
            }

            // Enforce FLAG_SECURE only when explicitly opted-in (default off so streaming previews render properly)
            LaunchedEffect(state.prefs.flagSecureEnabled) {
                if (state.prefs.flagSecureEnabled) {
                    window.setFlags(
                        WindowManager.LayoutParams.FLAG_SECURE,
                        WindowManager.LayoutParams.FLAG_SECURE,
                    )
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            // Lifecycle observer for privacy blur overlay & immediate background locking
            LaunchedEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> viewModel.onAppPaused()
                        Lifecycle.Event.ON_RESUME -> viewModel.onAppResumed()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
            }

            // Toast notifications
            LaunchedEffect(Unit) {
                viewModel.toastEvents.collect { message ->
                    Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
                }
            }

            // SAF Export `.enc.json` backup launcher (zero broad storage permissions)
            val exportLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json"),
            ) { uri: Uri? ->
                if (uri != null) {
                    scope.launch {
                        runCatching {
                            val json = viewModel.generateExportBackupJson()
                            withContext(Dispatchers.IO) {
                                contentResolver.openOutputStream(uri)?.use { stream ->
                                    stream.write(json.toByteArray(Charsets.UTF_8))
                                } ?: error("Unable to open output stream")
                            }
                        }.onSuccess {
                            viewModel.emitToast("Encrypted .enc.json backup saved")
                        }.onFailure {
                            viewModel.emitToast("Export failed: ${it.message}")
                        }
                    }
                }
            }

            LaunchedEffect(Unit) {
                viewModel.exportApprovedEvents.collect {
                    exportLauncher.launch(viewModel.backupService.buildTimestampedFileName())
                }
            }

            // SAF Import `.enc.json` backup launcher
            val importLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument(),
            ) { uri: Uri? ->
                if (uri != null) {
                    scope.launch {
                        runCatching {
                            val fileName = resolveDisplayName(uri) ?: "backup.enc.json"
                            val raw = withContext(Dispatchers.IO) {
                                contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                                    ?.use { it.readText() } ?: error("Cannot read backup file")
                            }
                            viewModel.inspectImportedBackup(raw, fileName)
                        }.onFailure {
                            viewModel.emitToast("Import failed: ${it.message}")
                        }
                    }
                }
            }

            // SAF APK file picker for in-app manual updates (zero broad storage permissions)
            val apkPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument(),
            ) { uri: Uri? ->
                if (uri != null) {
                    viewModel.stageLocalApkUpdate(uri)
                }
            }

            CipherVaultTheme {
                Surface(
                    color = ObsidianVoid,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent()
                                    viewModel.registerUserInteraction()
                                }
                            }
                        },
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        when {
                            state.isLoading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(color = ElectricCyan)
                                }
                            }

                            !state.isUnlocked -> {
                                VaultLockScreen(
                                    isInitialized = state.isVaultInitialized,
                                    isAuthenticating = state.isAuthenticating,
                                    authError = state.authError,
                                    canUseBiometricUnlock = state.canUseBiometricUnlock,
                                    autoPromptBiometric = state.canUseBiometricUnlock && !state.isPrivacyObscured,
                                    biometricStatusMessage = state.biometricCapability.statusMessage,
                                    passwordStrengthProvider = viewModel.crypto::computePasswordStrength,
                                    onCreateVault = viewModel::initializeVault,
                                    onUnlockPassword = viewModel::unlockWithPassword,
                                    onUnlockBiometric = { viewModel.unlockWithBiometrics(this@MainActivity) },
                                    onClearError = viewModel::clearAuthError,
                                )
                            }

                            else -> {
                                Crossfade(
                                    targetState = state.currentScreen,
                                    label = "vault_screen",
                                ) { screen ->
                                    when (screen) {
                                        is VaultScreen.Dashboard -> {
                                            DashboardScreen(
                                                state = state,
                                                onSearchChange = viewModel::setSearchQuery,
                                                onToggleSearchAllFolders = viewModel::toggleSearchAllFolders,
                                                onSelectCategory = viewModel::selectCategory,
                                                onSortChange = viewModel::setSortOption,
                                                onViewModeChange = viewModel::setViewMode,
                                                onOpenNewNote = viewModel::openNewNote,
                                                onOpenNewChecklist = viewModel::openNewChecklistNote,
                                                onOpenNote = viewModel::requestOpenNote,
                                                onLockVault = { viewModel.lockVault("Vault locked & keys purged") },
                                                onOpenSettings = viewModel::navigateToSettings,
                                                onOpenCategoryManager = { viewModel.setCategoryManagerVisible(true) },
                                                onInsertSampleNote = viewModel::insertSampleGuideNote,
                                                onSyncPillClick = {
                                                    if (state.isGoogleSignedIn) {
                                                        viewModel.triggerCloudSync()
                                                    } else {
                                                        triggerGoogleSignIn()
                                                    }
                                                },
                                                onGoogleSignInClick = triggerGoogleSignIn,
                                                onToggleFavorite = viewModel::toggleFavorite,
                                                onToggleSelectNote = viewModel::toggleNoteSelection,
                                                onSelectAll = viewModel::selectAllFiltered,
                                                onClearSelection = viewModel::clearSelection,
                                                onBulkStar = viewModel::bulkToggleFavorite,
                                                onBulkArchive = viewModel::bulkSetArchived,
                                                onBulkTrash = viewModel::bulkTrash,
                                                onBulkRestore = viewModel::bulkRestore,
                                                onBulkMoveCategory = viewModel::bulkMoveCategory,
                                                onBulkPermanentDelete = viewModel::bulkPermanentDelete,
                                                onEmptyTrash = viewModel::emptyTrash,
                                                onRestoreNote = { id -> viewModel.restoreNotes(listOf(id)) },
                                                onPermanentDeleteNote = { id -> viewModel.permanentlyDeleteNotes(listOf(id)) },
                                                onArchiveNote = { id, archived -> viewModel.setNotesArchived(listOf(id), archived) },
                                            )
                                        }

                                        is VaultScreen.Editor -> {
                                            NoteEditorScreen(
                                                note = state.activeEditorNote,
                                                initialCustomPin = screen.unlockedPin,
                                                categories = state.categories,
                                                startAsChecklist = screen.startAsChecklist,
                                                onBack = viewModel::navigateToDashboard,
                                                onSave = viewModel::saveNote,
                                                onDelete = viewModel::deleteNote,
                                                onPermanentDelete = { id -> viewModel.permanentlyDeleteNotes(listOf(id)) },
                                                onArchiveToggle = { id, archived -> viewModel.setNotesArchived(listOf(id), archived) },
                                                onRestore = { id -> viewModel.restoreNotes(listOf(id)) },
                                                onDraftChange = viewModel::updateActiveEditorDraft,
                                                onAutoSaveDraft = viewModel::saveNoteDraftSilent,
                                                onBeforeExternalPicker = viewModel::beginExternalPickerSession,
                                                onAfterExternalPicker = viewModel::endExternalPickerSession,
                                                onMessage = viewModel::emitToast,
                                            )
                                        }

                                        is VaultScreen.Settings -> {
                                            SettingsSecurityScreen(
                                                state = state,
                                                onBack = viewModel::navigateToDashboard,
                                                onAutoLockChange = viewModel::setAutoLockOption,
                                                onNoteLockTimeoutChange = viewModel::setNoteLockTimeout,
                                                onPrivacyBlurChange = viewModel::setPrivacyBlur,
                                                onFlagSecureChange = viewModel::setFlagSecure,
                                                onBiometricChange = viewModel::setBiometricEnabled,
                                                onAutoSyncChange = viewModel::setAutoSync,
                                                onGoogleSignIn = triggerGoogleSignIn,
                                                onGoogleSignOut = triggerGoogleSignOut,
                                                onSyncNow = { viewModel.triggerCloudSync() },
                                                onExportBackup = viewModel::requestExportBackup,
                                                onImportBackup = {
                                                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                                },
                                                onToggleLanServer = viewModel::toggleLanServer,
                                                onApproveLanLogin = viewModel::approveLanLogin,
                                                onDenyLanLogin = viewModel::denyLanLogin,
                                                onRevokeLanSession = viewModel::revokeLanSession,
                                                onRevokeAllLanSessions = viewModel::revokeAllLanSessions,
                                                onRotateLanPin = viewModel::rotateLanPin,
                                                passwordStrengthProvider = viewModel.crypto::computePasswordStrength,
                                                onChangeMasterPassword = viewModel::changeMasterPassword,
                                                onSetDuressPin = viewModel::setDuressPin,
                                                onClearDuressPin = viewModel::clearDuressPin,
                                                onQuickCheckUpdates = { viewModel.checkGitHubReleases() },
                                                onOpenUpdater = viewModel::navigateToUpdater,
                                                onWipeVault = viewModel::wipeLocalVault,
                                            )
                                        }

                                        is VaultScreen.Updater -> {
                                            UpdaterSettingsScreen(
                                                prefs = state.prefs,
                                                updateState = state.updateState,
                                                canInstallPackages = state.canInstallUpdates,
                                                cachedApksSizeBytes = state.cachedUpdateBytes,
                                                hasGithubToken = state.hasGithubToken,
                                                onBack = viewModel::navigateToSettings,
                                                onCheckGitHubReleases = { repo, pre ->
                                                    viewModel.checkGitHubReleases(repo, pre)
                                                },
                                                onSaveGithubRepo = viewModel::saveGithubRepoSlug,
                                                onSaveGithubToken = viewModel::saveGithubToken,
                                                onClearGithubToken = viewModel::clearGithubToken,
                                                onIncludePreReleasesChange = viewModel::setIncludePreReleases,
                                                onAutoCheckUpdatesChange = viewModel::setAutoCheckUpdates,
                                                onDownloadUpdate = viewModel::downloadUpdateApk,
                                                onCancelDownload = viewModel::cancelUpdateDownload,
                                                onInstallStagedApk = viewModel::installStagedUpdate,
                                                onPickLocalApk = {
                                                    apkPickerLauncher.launch(
                                                        arrayOf(
                                                            "application/vnd.android.package-archive",
                                                            "application/octet-stream",
                                                        ),
                                                    )
                                                },
                                                onCheckCustomUrl = viewModel::checkUpdateFromUrl,
                                                onOpenInstallPermissionSettings = viewModel::openInstallPermissionSettings,
                                                onClearUpdateCache = viewModel::clearUpdateCache,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Category Manager modal bottom sheet
                        if (state.showCategoryManager) {
                            CategoryManagerSheet(
                                categories = state.categories,
                                categoryCounts = state.categoryCounts,
                                onUpsertCategory = viewModel::upsertCategory,
                                onDeleteCategory = viewModel::deleteCategory,
                                onDismiss = { viewModel.setCategoryManagerVisible(false) },
                            )
                        }

                        // Two-Tier Note Unlock / Replace Backup verification dialog
                        state.pendingUnlockAction?.let { action ->
                            PendingUnlockDialog(
                                action = action,
                                errorMessage = state.notePinError,
                                onConfirm = viewModel::confirmUnlockPendingAction,
                                onDismiss = viewModel::dismissPendingUnlock,
                            )
                        }

                        // Backup Verification preview dialog before Merge / Replace
                        state.pendingBackupInspection?.let { inspection ->
                            BackupInspectionDialog(
                                inspection = inspection,
                                onMerge = { viewModel.restoreBackupMerge(inspection) },
                                onReplace = { viewModel.requestRestoreBackupReplace(inspection) },
                                onDismiss = viewModel::dismissBackupInspection,
                            )
                        }

                        // Global PC Web Login Approval prompt (same Wi-Fi only)
                        val pendingPcLogin = state.lanServer.pendingLogins.firstOrNull()
                        if (state.isUnlocked && pendingPcLogin != null) {
                            AlertDialog(
                                onDismissRequest = { viewModel.denyLanLogin(pendingPcLogin.requestId) },
                                containerColor = CyberSlateElevated,
                                title = {
                                    Text("Approve PC Web Login?", color = TextPrimary)
                                },
                                text = {
                                    Text(
                                        "${pendingPcLogin.deviceLabel} (${pendingPcLogin.clientIp}) on your local Wi-Fi wants to open CipherVault. Session auto-logs out after 7 days unopened.",
                                        color = TextSecondary,
                                    )
                                },
                                confirmButton = {
                                    Button(
                                        onClick = { viewModel.approveLanLogin(pendingPcLogin.requestId) },
                                        colors = ButtonDefaults.buttonColors(containerColor = VaultEmerald, contentColor = ObsidianVoid),
                                    ) {
                                        Text("Approve")
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { viewModel.denyLanLogin(pendingPcLogin.requestId) }) {
                                        Text("Deny", color = VaultCrimson)
                                    }
                                },
                            )
                        }

                        // Anti-Shoulder-Surf overlay when paused/backgrounded
                        AnimatedVisibility(
                            visible = state.isPrivacyObscured && state.isUnlocked,
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            PrivacyBlurOverlay()
                        }
                    }
                }
            }
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }
}
