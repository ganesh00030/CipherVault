package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AutoLockOption
import com.example.data.model.CryptoSpecs
import com.example.data.model.NoteLockTimeout
import com.example.data.model.SyncStatus
import com.example.ui.components.ChangeMasterPasswordDialog
import com.example.ui.components.DuressPinDialog
import com.example.ui.components.FormatRelativeTime
import com.example.ui.components.SyncStatusPill
import com.example.ui.components.glassCard
import com.example.ui.theme.CyberSlateCard
import com.example.ui.theme.CyberSlateElevated
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanBorder
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VaultAmber
import com.example.ui.theme.VaultCrimson
import com.example.ui.theme.VaultEmerald
import com.example.ui.viewmodel.VaultUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSecurityScreen(
    state: VaultUiState,
    onBack: () -> Unit,
    onAutoLockChange: (AutoLockOption) -> Unit,
    onNoteLockTimeoutChange: (NoteLockTimeout) -> Unit,
    onPrivacyBlurChange: (Boolean) -> Unit,
    onFlagSecureChange: (Boolean) -> Unit,
    onBiometricChange: (Boolean) -> Unit,
    onAutoSyncChange: (Boolean) -> Unit,
    onGoogleSignIn: () -> Unit,
    onGoogleSignOut: () -> Unit,
    onSyncNow: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onToggleLanServer: (Boolean) -> Unit,
    onApproveLanLogin: (String) -> Unit,
    onDenyLanLogin: (String) -> Unit,
    onRevokeLanSession: (String) -> Unit,
    onRevokeAllLanSessions: () -> Unit,
    onRotateLanPin: () -> Unit,
    passwordStrengthProvider: (String) -> Int,
    onChangeMasterPassword: (String, String, (String?) -> Unit) -> Unit,
    onSetDuressPin: (String) -> Unit,
    onClearDuressPin: () -> Unit,
    onWipeVault: () -> Unit,
) {
    BackHandler { onBack() }

    val clipboard = LocalClipboardManager.current
    var showWipeConfirm by remember { mutableStateOf(false) }
    var wipeConfirmText by remember { mutableStateOf("") }
    var showChangePwDialog by remember { mutableStateOf(false) }
    var showDuressDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ObsidianVoid,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianVoid)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to dashboard",
                        tint = TextPrimary,
                    )
                }
                Column {
                    Text(
                        text = "Security & Sync",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Encryption specs, Google auto-backup & exports",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Encryption Specs
            SettingsCard(title = "Zero-Knowledge Cryptography", icon = Icons.Rounded.Security, accent = ElectricCyan) {
                SpecRow("Cipher", CryptoSpecs.CIPHER_ALGORITHM)
                SpecRow("KDF", "${CryptoSpecs.KDF_ALGORITHM} (${CryptoSpecs.PBKDF2_ITERATIONS} rounds)")
                SpecRow("Salt / IV", "${CryptoSpecs.SALT_BYTES}-byte salt · ${CryptoSpecs.IV_BYTES}-byte random IV")
                SpecRow("Key Storage", "RAM only — purged on lock or timeout")
                SpecRow("Note Count", "${state.allNotes.size} encrypted entries in Room")
            }

            // 2. Auto-lock & Biometrics
            SettingsCard(title = "Vault Lock & Privacy Shield", icon = Icons.Rounded.LockClock, accent = CyberViolet) {
                Text("Inactivity Auto-Lock Timer", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AutoLockOption.entries.forEach { option ->
                        val selected = option == state.prefs.autoLockOption
                        FilterChip(
                            selected = selected,
                            onClick = { onAutoLockChange(option) },
                            label = { Text(option.label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = CyberSlateCard,
                                labelColor = TextSecondary,
                                selectedContainerColor = CyberViolet.copy(alpha = 0.25f),
                                selectedLabelColor = CyberViolet,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = ElectricCyanBorder,
                                selectedBorderColor = CyberViolet,
                            ),
                        )
                    }
                }

                Text("Locked Note Auto-Lock", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NoteLockTimeout.entries.forEach { option ->
                        val selected = option == state.prefs.noteLockTimeout
                        FilterChip(
                            selected = selected,
                            onClick = { onNoteLockTimeoutChange(option) },
                            label = { Text(option.label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = CyberSlateCard,
                                labelColor = TextSecondary,
                                selectedContainerColor = ElectricCyan.copy(alpha = 0.22f),
                                selectedLabelColor = ElectricCyan,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = ElectricCyanBorder,
                                selectedBorderColor = ElectricCyan,
                            ),
                            modifier = Modifier.testTag("note_lock_timeout_${option.name.lowercase()}"),
                        )
                    }
                }

                HorizontalDivider(color = HairlineDivider)

                ToggleSettingRow(
                    icon = Icons.Rounded.Fingerprint,
                    title = "Biometric Unlock Bridge",
                    subtitle = state.biometricCapability.statusMessage,
                    checked = state.prefs.biometricEnabled,
                    onCheckedChange = onBiometricChange,
                    testTag = "biometric_toggle",
                )

                ToggleSettingRow(
                    icon = Icons.Rounded.Shield,
                    title = "Anti-Shoulder-Surf Privacy Blur",
                    subtitle = "Blurs vault viewport when moving to background or app switcher",
                    checked = state.prefs.privacyBlurEnabled,
                    onCheckedChange = onPrivacyBlurChange,
                    testTag = "privacy_blur_toggle",
                )

                ToggleSettingRow(
                    icon = Icons.Rounded.VisibilityOff,
                    title = "Block Screenshots & Screen Cast",
                    subtitle = "Enables Android FLAG_SECURE (blacks out screenshots & remote previews)",
                    checked = state.prefs.flagSecureEnabled,
                    onCheckedChange = onFlagSecureChange,
                    testTag = "flag_secure_toggle",
                )

                if (!state.isDecoyMode) {
                    HorizontalDivider(color = HairlineDivider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showChangePwDialog = true },
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("change_master_password_button"),
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Master Key", color = ElectricCyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { showDuressDialog = true },
                            border = BorderStroke(
                                1.dp,
                                if (state.prefs.hasDuressPin) VaultAmber.copy(alpha = 0.7f) else ElectricCyanBorder,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("duress_pin_button"),
                        ) {
                            Icon(
                                Icons.Rounded.PrivacyTip,
                                contentDescription = null,
                                tint = if (state.prefs.hasDuressPin) VaultAmber else TextSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (state.prefs.hasDuressPin) "Duress: On" else "Duress PIN",
                                color = if (state.prefs.hasDuressPin) VaultAmber else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // 2b. PC Web Access (Same Local Wi-Fi Network Only)
            val lan = state.lanServer
            SettingsCard(
                title = "PC Web Access (Same Wi-Fi)",
                icon = Icons.Rounded.Computer,
                accent = if (lan.isRunning) VaultEmerald else ElectricCyan,
            ) {
                ToggleSettingRow(
                    icon = Icons.Rounded.Wifi,
                    title = if (lan.isRunning) "LAN Server Active" else "Enable Same-Network Access",
                    subtitle = "Open CipherVault in a PC browser or WebView on this Wi-Fi only",
                    checked = lan.isRunning,
                    onCheckedChange = onToggleLanServer,
                    testTag = "lan_server_toggle",
                )
                if (lan.isRunning) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassCard(12, VaultEmerald.copy(alpha = 0.45f), Color(0xFF0A1424))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("OPEN ON PC (SAME WI-FI)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(
                                    text = lan.url,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = VaultEmerald,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { clipboard.setText(AnnotatedString(lan.url)) },
                                modifier = Modifier.testTag("copy_lan_url_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy PC URL",
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        HorizontalDivider(color = HairlineDivider)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("PAIRING PIN", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(
                                    text = lan.pairingPin,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        letterSpacing = 4.sp,
                                    ),
                                    color = VaultAmber,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "${lan.connectedCount} active",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary,
                                )
                                IconButton(
                                    onClick = onRotateLanPin,
                                    modifier = Modifier.testTag("rotate_lan_pin_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Generate new pairing PIN",
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Pending PC login approval requests
                    if (lan.pendingLogins.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Pending Login Approvals",
                                style = MaterialTheme.typography.labelLarge,
                                color = VaultAmber,
                            )
                            lan.pendingLogins.forEach { req ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .glassCard(12, VaultAmber.copy(alpha = 0.55f), Color(0xFF1A1508))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "${req.deviceLabel} · ${req.clientIp}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onApproveLanLogin(req.requestId) },
                                            colors = ButtonDefaults.buttonColors(containerColor = VaultEmerald, contentColor = ObsidianVoid),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("approve_lan_${req.requestId}"),
                                        ) {
                                            Text("Approve Login")
                                        }
                                        OutlinedButton(
                                            onClick = { onDenyLanLogin(req.requestId) },
                                            border = BorderStroke(1.dp, VaultCrimson.copy(alpha = 0.65f)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("deny_lan_${req.requestId}"),
                                        ) {
                                            Text("Deny", color = VaultCrimson)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Active PC sessions with per-device remote logout + 7-day countdown
                    if (lan.activeSessions.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Connected PC Sessions",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = VaultEmerald,
                                )
                                TextButton(
                                    onClick = onRevokeAllLanSessions,
                                    modifier = Modifier.testTag("logout_all_lan_button"),
                                ) {
                                    Text("Logout All", color = VaultCrimson, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            lan.activeSessions.forEach { session ->
                                val remainingMs = (session.expiresAt - System.currentTimeMillis()).coerceAtLeast(0L)
                                val remainingDays = remainingMs / (24L * 60L * 60L * 1000L)
                                val remainingHours = (remainingMs / (60L * 60L * 1000L)) % 24L
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .glassCard(12, HairlineDivider, Color(0xFF0A0F1D))
                                        .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = session.deviceLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                        )
                                        Text(
                                            text = "${session.clientIp} · Auto-logout in ${remainingDays}d ${remainingHours}h",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted,
                                        )
                                    }
                                    TextButton(
                                        onClick = { onRevokeLanSession(session.id) },
                                        modifier = Modifier.testTag("logout_lan_${session.id}"),
                                    ) {
                                        Text("Logout", color = VaultCrimson, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "Same Wi-Fi only · Every login requires phone approval · Sessions persist if you close/reopen the app and auto-resume when unlocked · Auto-logout after ${lan.autoLogoutDays} days unopened on PC.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                    )
                } else if (!lan.errorMessage.isNullOrBlank()) {
                    Text(
                        text = lan.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = VaultCrimson,
                    )
                }
            }

            // 3. Automated Google Cloud Encrypted Backup
            SettingsCard(title = "Google Cloud Encrypted Backup", icon = Icons.Rounded.CloudSync, accent = ElectricCyan) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.isGoogleSignedIn) {
                                state.googleAccountEmail.ifBlank { state.prefs.driveAccountEmail.ifBlank { "Google Account Connected" } }
                            } else {
                                "Not signed in (local-only mode)"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (state.isGoogleSignedIn) {
                                "Automatic setup · AES-256-GCM ciphertext only"
                            } else {
                                "Sign in once — zero manual setup required"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )
                    }
                    SyncStatusPill(
                        status = state.syncStatus,
                        onClick = {
                            if (state.isGoogleSignedIn) onSyncNow() else onGoogleSignIn()
                        },
                    )
                }

                if (state.prefs.lastSyncedAt > 0L) {
                    Text(
                        text = "Last encrypted backup: ${FormatRelativeTime(state.prefs.lastSyncedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = VaultEmerald,
                    )
                }

                ToggleSettingRow(
                    icon = Icons.Rounded.CloudUpload,
                    title = "Auto-Backup on Save & Unlock",
                    subtitle = "Automatically syncs encrypted notes when signed in",
                    checked = state.prefs.autoSyncEnabled,
                    onCheckedChange = onAutoSyncChange,
                    testTag = "auto_sync_toggle",
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.isGoogleSignedIn) {
                        Button(
                            onClick = onSyncNow,
                            enabled = state.syncStatus != SyncStatus.SYNCING,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sync_now_button"),
                        ) {
                            Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sync Now")
                        }
                        OutlinedButton(
                            onClick = onGoogleSignOut,
                            border = BorderStroke(1.dp, VaultAmber.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("google_sign_out_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = VaultAmber, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sign Out", color = VaultAmber)
                        }
                    } else {
                        Button(
                            onClick = onGoogleSignIn,
                            enabled = !state.isGoogleSigningIn,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("google_sign_in_button"),
                        ) {
                            if (state.isGoogleSigningIn) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = ObsidianVoid,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Connecting to Google…")
                            } else {
                                Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Sign in with Google", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                Text(
                    text = "Only AES-256-GCM encrypted ciphertext, IVs, and salts leave this device. Your Master Password never leaves RAM.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                )
            }

            // 4. Local Encrypted Backup & Restore
            SettingsCard(title = "Local Encrypted Backup (.enc.json)", icon = Icons.Rounded.UploadFile, accent = VaultEmerald) {
                Text(
                    text = "Export the full ciphertext vault as a timestamped JSON envelope or restore via Merge / Replace using Android Storage Access Framework.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onExportBackup,
                        colors = ButtonDefaults.buttonColors(containerColor = VaultEmerald, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_backup_button"),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export")
                    }
                    OutlinedButton(
                        onClick = onImportBackup,
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_backup_button"),
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import", color = ElectricCyan)
                    }
                }
            }

            // 5. Sync Audit Logs
            SettingsCard(title = "Sync & Security Audit Log", icon = Icons.Rounded.Security, accent = TextSecondary) {
                if (state.syncLogs.isEmpty()) {
                    Text("No sync or backup events recorded yet.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.syncLogs.take(8).forEach { log ->
                            val badgeColor = when (log.status) {
                                "OK" -> VaultEmerald
                                "OFFLINE" -> VaultAmber
                                "ERROR" -> VaultCrimson
                                else -> TextSecondary
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .glassCard(10, HairlineDivider, Color(0xFF0A0F1D))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "${log.action} · ${log.status}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = badgeColor,
                                    )
                                    Text(
                                        text = FormatRelativeTime(log.timestamp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                    )
                                }
                                Text(log.detail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }

            // 6. Danger Zone
            SettingsCard(title = "Emergency Danger Zone", icon = Icons.Rounded.DeleteForever, accent = VaultCrimson) {
                Text(
                    text = "Irreversibly erases all encrypted notes, custom categories, sync logs, biometric wrappers, and vault salt from this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Button(
                    onClick = {
                        wipeConfirmText = ""
                        showWipeConfirm = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VaultCrimson, contentColor = TextPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wipe_vault_button"),
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Wipe Local Vault", fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            containerColor = CyberSlateElevated,
            title = { Text("Wipe Local Vault?", color = VaultCrimson) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Type WIPE below to permanently destroy all local encrypted data. Make sure you have exported an .enc.json backup first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    OutlinedTextField(
                        value = wipeConfirmText,
                        onValueChange = { wipeConfirmText = it },
                        singleLine = true,
                        placeholder = { Text("Type WIPE") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VaultCrimson,
                            unfocusedBorderColor = VaultCrimson.copy(alpha = 0.4f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wipe_confirm_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWipeConfirm = false
                        onWipeVault()
                    },
                    enabled = wipeConfirmText.trim().equals("WIPE", ignoreCase = true),
                    colors = ButtonDefaults.buttonColors(containerColor = VaultCrimson, contentColor = TextPrimary),
                    modifier = Modifier.testTag("confirm_wipe_button"),
                ) {
                    Text("Destroy Vault")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirm = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
        )
    }

    if (showChangePwDialog) {
        ChangeMasterPasswordDialog(
            passwordStrengthProvider = passwordStrengthProvider,
            onConfirm = onChangeMasterPassword,
            onDismiss = { showChangePwDialog = false },
        )
    }

    if (showDuressDialog) {
        DuressPinDialog(
            hasExistingPin = state.prefs.hasDuressPin,
            onSetPin = onSetDuressPin,
            onClearPin = onClearDuressPin,
            onDismiss = { showDuressDialog = false },
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(18, accent.copy(alpha = 0.28f), CyberSlateCard.copy(alpha = 0.88f))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
        content()
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ToggleSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianVoid,
                checkedTrackColor = ElectricCyan,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = CyberSlateElevated,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
