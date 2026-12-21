package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.services.AppUpdateState
import com.example.ui.theme.CyberSlateCard
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VaultAmber
import com.example.ui.theme.VaultCrimson
import com.example.ui.theme.VaultEmerald

/**
 * Compact summary card inside Security & Sync Settings that links to the dedicated
 * In-App Updater screen (`UpdaterSettingsScreen`).
 */
@Composable
fun AppUpdateCard(
    updateState: AppUpdateState,
    onCheckNow: () -> Unit,
    onOpenUpdater: () -> Unit,
) {
    val badgeInfo = when (updateState) {
        is AppUpdateState.UpdateAvailable -> "v${updateState.versionName} available" to VaultAmber
        is AppUpdateState.ReadyToInstall -> "Ready to install" to VaultEmerald
        is AppUpdateState.Downloading -> {
            val label = if (updateState.progressPercent >= 0) "${updateState.progressPercent}%" else "Downloading…"
            label to ElectricCyan
        }
        is AppUpdateState.Checking -> "Checking…" to ElectricCyan
        is AppUpdateState.UpToDate -> "Up to date" to VaultEmerald
        is AppUpdateState.Error -> "Check issue" to VaultCrimson
        is AppUpdateState.Idle -> "v${BuildConfig.VERSION_NAME}" to TextSecondary
    }

    val isBusy = updateState is AppUpdateState.Checking || updateState is AppUpdateState.Downloading

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(18, badgeInfo.second.copy(alpha = 0.30f), CyberSlateCard.copy(alpha = 0.88f))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.app_updates_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = badgeInfo.second.copy(alpha = 0.16f),
            ) {
                Text(
                    text = badgeInfo.first,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = badgeInfo.second,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        Text(
            text = "Installed v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onCheckNow,
                enabled = !isBusy,
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("settings_quick_check_update_button"),
            ) {
                if (updateState is AppUpdateState.Checking) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = ElectricCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Checking…", color = ElectricCyan, maxLines = 1)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Check Now", color = ElectricCyan, maxLines = 1)
                }
            }

            Button(
                onClick = onOpenUpdater,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = ObsidianVoid,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("open_updater_screen_button"),
            ) {
                Text(
                    text = "Open Updater",
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
