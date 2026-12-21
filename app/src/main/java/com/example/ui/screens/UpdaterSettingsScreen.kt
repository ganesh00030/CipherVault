package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Source
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.local.VaultPrefsState
import com.example.services.AppUpdateState
import com.example.ui.components.FormatRelativeTime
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
import java.util.Locale

@Composable
fun UpdaterSettingsScreen(
    prefs: VaultPrefsState,
    updateState: AppUpdateState,
    canInstallPackages: Boolean,
    cachedApksSizeBytes: Long,
    hasGithubToken: Boolean,
    onBack: () -> Unit,
    onCheckGitHubReleases: (String, Boolean) -> Unit,
    onSaveGithubRepo: (String) -> Unit,
    onSaveGithubToken: (String) -> Unit,
    onClearGithubToken: () -> Unit,
    onIncludePreReleasesChange: (Boolean) -> Unit,
    onAutoCheckUpdatesChange: (Boolean) -> Unit,
    onDownloadUpdate: (String) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallStagedApk: (String) -> Unit,
    onPickLocalApk: () -> Unit,
    onCheckCustomUrl: (String) -> Unit,
    onOpenInstallPermissionSettings: () -> Unit,
    onClearUpdateCache: () -> Unit,
) {
    BackHandler { onBack() }

    var repoInput by remember { mutableStateOf(prefs.githubRepoSlug) }
    var tokenInput by remember { mutableStateOf("") }
    var showTokenSection by remember { mutableStateOf(false) }
    var customUrlInput by remember { mutableStateOf(prefs.updateSourceUrl) }
    var showCustomUrlCard by remember { mutableStateOf(prefs.updateSourceUrl.isNotBlank()) }

    LaunchedEffect(updateState) {
        if (updateState is AppUpdateState.Error &&
            updateState.message.contains("token", ignoreCase = true)
        ) {
            showTokenSection = true
        }
    }

    LaunchedEffect(prefs.githubRepoSlug) {
        if (repoInput.isBlank()) repoInput = prefs.githubRepoSlug
    }
    LaunchedEffect(prefs.updateSourceUrl) {
        if (customUrlInput.isBlank() && prefs.updateSourceUrl.isNotBlank()) {
            customUrlInput = prefs.updateSourceUrl
        }
    }

    val isBusy = updateState is AppUpdateState.Checking || updateState is AppUpdateState.Downloading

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
                    modifier = Modifier.testTag("updater_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to settings",
                        tint = TextPrimary,
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.app_updates_screen_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "GitHub Releases checker & direct APK installer",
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
            // 1. Hero Version & Primary Check Action
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard(20, ElectricCyan.copy(alpha = 0.35f), CyberSlateCard.copy(alpha = 0.92f))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(ElectricCyan.copy(alpha = 0.14f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CipherVault v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Build ${BuildConfig.VERSION_CODE} · ${BuildConfig.APPLICATION_ID}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (prefs.lastUpdateCheckAt > 0L) {
                            "Last checked ${FormatRelativeTime(prefs.lastUpdateCheckAt)}"
                        } else {
                            "Never checked yet"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Text(
                        text = if (prefs.includePreReleases) "Pre-releases ON" else "Stable only",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = if (prefs.includePreReleases) VaultAmber else VaultEmerald,
                    )
                }

                Button(
                    onClick = { onCheckGitHubReleases(repoInput, prefs.includePreReleases) },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = ObsidianVoid,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("check_github_releases_button"),
                ) {
                    if (updateState is AppUpdateState.Checking) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = ObsidianVoid,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Checking GitHub Releases…", fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.app_updates_check_github),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // 2. Dynamic Update Status Card
            when (updateState) {
                is AppUpdateState.Idle -> Unit
                is AppUpdateState.Checking -> Unit

                is AppUpdateState.UpToDate -> {
                    StatusBannerCard(
                        icon = Icons.Rounded.CheckCircle,
                        accent = VaultEmerald,
                        title = "Up to Date",
                        message = updateState.message,
                    )
                }

                is AppUpdateState.UpdateAvailable -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassCard(18, VaultAmber.copy(alpha = 0.55f), Color(0xFF1A1508))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NewReleases,
                                    contentDescription = null,
                                    tint = VaultAmber,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column {
                                    Text(
                                        text = "v${updateState.versionName} Available",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = VaultAmber,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = buildString {
                                            append(updateState.sourceLabel)
                                            if (updateState.publishedAt.isNotBlank()) {
                                                append(" · ")
                                                append(updateState.publishedAt)
                                            }
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                            if (updateState.assetSizeBytes > 0L) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = VaultAmber.copy(alpha = 0.16f),
                                ) {
                                    Text(
                                        text = formatBytes(updateState.assetSizeBytes),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = VaultAmber,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        if (updateState.assetName.isNotBlank()) {
                            Text(
                                text = "Asset: ${updateState.assetName}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (updateState.releaseNotes.isNotBlank()) {
                            HorizontalDivider(color = HairlineDivider)
                            Text(
                                text = "Release Notes",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                            )
                            Text(
                                text = updateState.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }

                        Button(
                            onClick = { onDownloadUpdate(updateState.apkUrl) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VaultAmber,
                                contentColor = ObsidianVoid,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("download_github_update_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.app_updates_download),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                is AppUpdateState.Downloading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassCard(18, ElectricCyan.copy(alpha = 0.45f), CyberSlateCard.copy(alpha = 0.92f))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (updateState.progressPercent >= 0) {
                                    "Downloading Update… ${updateState.progressPercent}%"
                                } else {
                                    "Downloading & Verifying…"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = ElectricCyan,
                            )
                            TextButton(
                                onClick = onCancelDownload,
                                modifier = Modifier.testTag("cancel_update_download_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = VaultCrimson,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Cancel", color = VaultCrimson)
                            }
                        }

                        if (updateState.progressPercent >= 0) {
                            LinearProgressIndicator(
                                progress = { updateState.progressPercent / 100f },
                                color = ElectricCyan,
                                trackColor = HairlineDivider,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            LinearProgressIndicator(
                                color = ElectricCyan,
                                trackColor = HairlineDivider,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (updateState.bytesDownloaded > 0L) {
                            val progressDetail = if (updateState.totalBytes > 0L) {
                                "${formatBytes(updateState.bytesDownloaded)} / ${formatBytes(updateState.totalBytes)}"
                            } else {
                                formatBytes(updateState.bytesDownloaded)
                            }
                            Text(
                                text = progressDetail,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = TextMuted,
                            )
                        }
                    }
                }

                is AppUpdateState.ReadyToInstall -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassCard(18, VaultEmerald.copy(alpha = 0.55f), Color(0xFF0A1424))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = VaultEmerald,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "Ready to Install v${updateState.versionName} (build ${updateState.versionCode})",
                                style = MaterialTheme.typography.titleSmall,
                                color = VaultEmerald,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Text(
                            text = "Verified package ID matches ${BuildConfig.APPLICATION_ID}. Installing updates CipherVault in place without deleting your notes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Button(
                            onClick = { onInstallStagedApk(updateState.apkPath) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VaultEmerald,
                                contentColor = ObsidianVoid,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("updater_install_now_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.InstallMobile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.app_updates_install_now),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                is AppUpdateState.Error -> {
                    StatusBannerCard(
                        icon = Icons.Rounded.ErrorOutline,
                        accent = VaultCrimson,
                        title = "Update Check Issue",
                        message = updateState.message,
                        actionLabel = "Retry",
                        onAction = { onCheckGitHubReleases(repoInput, prefs.includePreReleases) },
                    )
                }
            }

            // 3. GitHub Repository Configuration Card
            UpdaterSectionCard(
                title = "GitHub Repository",
                icon = Icons.Rounded.Source,
                accent = CyberViolet,
            ) {
                OutlinedTextField(
                    value = repoInput,
                    onValueChange = { repoInput = it },
                    singleLine = true,
                    label = { Text("Repository (owner/repo)") },
                    placeholder = { Text(VaultPrefsState.DEFAULT_GITHUB_REPO) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberViolet,
                        unfocusedBorderColor = ElectricCyanBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedLabelColor = CyberViolet,
                        unfocusedLabelColor = TextMuted,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("github_repo_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onSaveGithubRepo(repoInput) },
                        enabled = !isBusy && repoInput.isNotBlank(),
                        border = BorderStroke(1.dp, CyberViolet.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_github_repo_button"),
                    ) {
                        Text("Save Repo", color = CyberViolet)
                    }
                    TextButton(
                        onClick = {
                            repoInput = VaultPrefsState.DEFAULT_GITHUB_REPO
                            onSaveGithubRepo(VaultPrefsState.DEFAULT_GITHUB_REPO)
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("reset_github_repo_button"),
                    ) {
                        Text("Reset Default", color = TextSecondary)
                    }
                }

                HorizontalDivider(color = HairlineDivider)

                UpdaterToggleRow(
                    title = "Include Pre-releases",
                    subtitle = "Also check beta/rc tags published on GitHub",
                    checked = prefs.includePreReleases,
                    onCheckedChange = onIncludePreReleasesChange,
                    testTag = "include_prereleases_toggle",
                )

                UpdaterToggleRow(
                    title = "Auto-check on Vault Unlock",
                    subtitle = "Silently checks GitHub once per session when online",
                    checked = prefs.autoCheckUpdates,
                    onCheckedChange = onAutoCheckUpdatesChange,
                    testTag = "auto_check_updates_toggle",
                )

                HorizontalDivider(color = HairlineDivider)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showTokenSection = !showTokenSection }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Private Repo Token (Optional)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                        Text(
                            text = if (hasGithubToken) {
                                "Encrypted token saved on device"
                            } else {
                                "Required only if your GitHub repo is private"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasGithubToken) VaultEmerald else TextMuted,
                        )
                    }
                    Icon(
                        imageVector = if (showTokenSection) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (showTokenSection) "Collapse token settings" else "Expand token settings",
                        tint = TextSecondary,
                    )
                }

                AnimatedVisibility(visible = showTokenSection) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Use a read-only GitHub Personal Access Token (Contents: Read-only). Encrypted on-device with Android Keystore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                        )
                        OutlinedTextField(
                            value = tokenInput,
                            onValueChange = { tokenInput = it },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            label = {
                                Text(
                                    if (hasGithubToken) "Replace Saved Token" else "GitHub Access Token",
                                )
                            },
                            placeholder = { Text("github_pat_...") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyberViolet,
                                unfocusedBorderColor = ElectricCyanBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = CyberViolet,
                                unfocusedLabelColor = TextMuted,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("github_token_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onSaveGithubToken(tokenInput)
                                    tokenInput = ""
                                },
                                enabled = !isBusy && tokenInput.isNotBlank(),
                                border = BorderStroke(1.dp, CyberViolet.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("save_github_token_button"),
                            ) {
                                Text("Save Token", color = CyberViolet)
                            }
                            if (hasGithubToken) {
                                TextButton(
                                    onClick = {
                                        tokenInput = ""
                                        onClearGithubToken()
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("clear_github_token_button"),
                                ) {
                                    Text("Clear", color = VaultCrimson)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Installer Readiness & Local APK Fallback
            UpdaterSectionCard(
                title = "Installer & Local APK",
                icon = Icons.Rounded.Security,
                accent = if (canInstallPackages) VaultEmerald else VaultAmber,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (canInstallPackages) {
                                "Install permission granted"
                            } else {
                                "Install permission needed"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (canInstallPackages) VaultEmerald else VaultAmber,
                        )
                        Text(
                            text = if (canInstallPackages) {
                                "CipherVault can launch Android's package installer for verified APKs."
                            } else {
                                "Allow 'Install unknown apps' in Android Settings to install downloaded updates."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                        )
                    }
                    if (!canInstallPackages) {
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onOpenInstallPermissionSettings,
                            border = BorderStroke(1.dp, VaultAmber.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("grant_install_permission_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                tint = VaultAmber,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Allow", color = VaultAmber)
                        }
                    }
                }

                HorizontalDivider(color = HairlineDivider)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onPickLocalApk,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("updater_pick_local_apk_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.app_updates_install_file),
                            color = ElectricCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = onClearUpdateCache,
                        enabled = !isBusy && cachedApksSizeBytes > 0L,
                        border = BorderStroke(1.dp, HairlineDivider),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("clear_update_cache_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Clear cached APKs",
                            tint = if (cachedApksSizeBytes > 0L) TextPrimary else TextMuted,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (cachedApksSizeBytes > 0L) formatBytes(cachedApksSizeBytes) else "Empty",
                            color = if (cachedApksSizeBytes > 0L) TextPrimary else TextMuted,
                        )
                    }
                }
            }

            // 5. Optional Custom HTTPS URL (update.json or direct .apk)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard(18, HairlineDivider, CyberSlateCard.copy(alpha = 0.85f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCustomUrlCard = !showCustomUrlCard }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Custom HTTPS URL (Optional)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                    }
                    Icon(
                        imageVector = if (showCustomUrlCard) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (showCustomUrlCard) "Collapse" else "Expand",
                        tint = TextSecondary,
                    )
                }

                AnimatedVisibility(visible = showCustomUrlCard) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Check a hosted update.json manifest or download directly from a public https:// .apk link.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                        )
                        OutlinedTextField(
                            value = customUrlInput,
                            onValueChange = { customUrlInput = it },
                            singleLine = true,
                            label = { Text("HTTPS Update URL") },
                            placeholder = { Text(stringResource(R.string.app_updates_url_hint)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricCyan,
                                unfocusedBorderColor = ElectricCyanBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = ElectricCyan,
                                unfocusedLabelColor = TextMuted,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_update_url_input"),
                        )
                        OutlinedButton(
                            onClick = { onCheckCustomUrl(customUrlInput) },
                            enabled = !isBusy && customUrlInput.isNotBlank(),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("check_custom_update_url_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.app_updates_check),
                                color = ElectricCyan,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun UpdaterSectionCard(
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
private fun UpdaterToggleRow(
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
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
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

@Composable
private fun StatusBannerCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(16, accent.copy(alpha = 0.45f), Color(0xFF0A0F1D))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = accent, fontWeight = FontWeight.SemiBold)
            Text(message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        if (actionLabel != null && onAction != null) {
            TextButton(
                onClick = onAction,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("updater_retry_button"),
            ) {
                Text(actionLabel, color = accent, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.1f MB", mb)
}
