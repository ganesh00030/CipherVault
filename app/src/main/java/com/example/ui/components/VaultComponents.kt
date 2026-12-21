package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BackupInspection
import com.example.data.model.NoteLockMode
import com.example.data.model.PendingUnlockAction
import com.example.data.model.SyncStatus
import com.example.ui.theme.CyberSlateCard
import com.example.ui.theme.CyberSlateElevated
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VaultAmber
import com.example.ui.theme.VaultCrimson
import com.example.ui.theme.VaultEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun Modifier.glassCard(
    cornerRadius: Int = 18,
    accentBorder: Color = ElectricCyanBorder,
    fillColor: Color = CyberSlateCard.copy(alpha = 0.88f),
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius.dp))
    .background(fillColor)
    .border(1.dp, accentBorder, RoundedCornerShape(cornerRadius.dp))

/**
 * Multi-layered frosted glass card tinted with a category's color shade.
 * Uses translucent diagonal gradients and a specular top-left rim for depth.
 */
fun Modifier.frostedGlassCard(
    accentColor: Color,
    cornerRadius: Int = 18,
    isLocked: Boolean = false,
): Modifier {
    val shape = RoundedCornerShape(cornerRadius.dp)
    val primaryTint = if (isLocked) CyberViolet else accentColor
    val fillBrush = Brush.linearGradient(
        colors = listOf(
            primaryTint.copy(alpha = if (isLocked) 0.24f else 0.22f),
            Color(0xFF141C2E).copy(alpha = 0.66f),
            accentColor.copy(alpha = 0.14f),
            Color(0xFF0B1120).copy(alpha = 0.78f),
        ),
    )
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.30f),
            primaryTint.copy(alpha = 0.58f),
            accentColor.copy(alpha = 0.22f),
            Color.White.copy(alpha = 0.08f),
        ),
    )
    return this
        .clip(shape)
        .background(fillBrush)
        .border(1.dp, rimBrush, shape)
}

/**
 * Ambient multi-shade frosted glass backdrop that shifts smoothly with the active category color.
 * Uses proportional Canvas gradients so glow placement scales across phones, foldables, and tablets.
 */
@Composable
fun AmbientFrostedBackground(
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val secondaryShade = remember(accentColor) {
        Color(
            red = (accentColor.red * 0.50f + 0.14f).coerceIn(0f, 1f),
            green = (accentColor.green * 0.42f + 0.10f).coerceIn(0f, 1f),
            blue = (accentColor.blue * 0.78f + 0.20f).coerceIn(0f, 1f),
            alpha = 1f,
        )
    }
    val softHighlight = remember(accentColor) {
        Color(
            red = (accentColor.red * 0.65f + 0.35f).coerceIn(0f, 1f),
            green = (accentColor.green * 0.65f + 0.35f).coerceIn(0f, 1f),
            blue = (accentColor.blue * 0.65f + 0.35f).coerceIn(0f, 1f),
            alpha = 1f,
        )
    }
    androidx.compose.foundation.Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.28f),
                        secondaryShade.copy(alpha = 0.18f),
                        ObsidianVoid,
                    ),
                ),
            ),
    ) {
        val maxDim = maxOf(size.width, size.height)
        // Upper-left luminous frosted glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.38f),
                    accentColor.copy(alpha = 0.14f),
                    Color.Transparent,
                ),
                center = androidx.compose.ui.geometry.Offset(size.width * 0.15f, size.height * 0.12f),
                radius = maxDim * 0.55f,
            ),
            radius = maxDim * 0.55f,
            center = androidx.compose.ui.geometry.Offset(size.width * 0.15f, size.height * 0.12f),
        )
        // Mid-right soft frosted highlight orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    softHighlight.copy(alpha = 0.16f),
                    accentColor.copy(alpha = 0.08f),
                    Color.Transparent,
                ),
                center = androidx.compose.ui.geometry.Offset(size.width * 0.90f, size.height * 0.42f),
                radius = maxDim * 0.45f,
            ),
            radius = maxDim * 0.45f,
            center = androidx.compose.ui.geometry.Offset(size.width * 0.90f, size.height * 0.42f),
        )
        // Lower-left deep secondary frosted shade
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    secondaryShade.copy(alpha = 0.30f),
                    accentColor.copy(alpha = 0.10f),
                    Color.Transparent,
                ),
                center = androidx.compose.ui.geometry.Offset(size.width * 0.25f, size.height * 0.88f),
                radius = maxDim * 0.52f,
            ),
            radius = maxDim * 0.52f,
            center = androidx.compose.ui.geometry.Offset(size.width * 0.25f, size.height * 0.88f),
        )
        // Subtle diagonal frosted glass sheen
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.06f),
                    Color.Transparent,
                    accentColor.copy(alpha = 0.07f),
                ),
            ),
        )
    }
}

@Composable
fun SyncStatusPill(
    status: SyncStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent by animateColorAsState(
        targetValue = when (status) {
            SyncStatus.SYNCED -> VaultEmerald
            SyncStatus.SYNCING -> ElectricCyan
            SyncStatus.OFFLINE -> VaultAmber
            SyncStatus.UNLINKED -> TextMuted
            SyncStatus.ERROR -> VaultCrimson
        },
        label = "sync_accent",
    )
    val icon = when (status) {
        SyncStatus.SYNCED -> Icons.Rounded.CloudDone
        SyncStatus.SYNCING -> Icons.Rounded.CloudSync
        SyncStatus.OFFLINE -> Icons.Rounded.CloudOff
        SyncStatus.UNLINKED -> Icons.Rounded.CloudQueue
        SyncStatus.ERROR -> Icons.Rounded.ErrorOutline
    }

    val pulseTransition = rememberInfiniteTransition(label = "sync_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = if (status == SyncStatus.SYNCING) 0.45f else 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "pulse_alpha",
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier.testTag("drive_sync_pill"),
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .alpha(pulseAlpha),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "Google cloud backup status: ${status.label}",
                tint = accent,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = status.label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun PrivacyBlurOverlay() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ObsidianVoid.copy(alpha = 0.97f),
                        Color(0xFF0B1325).copy(alpha = 0.98f),
                        ObsidianVoid.copy(alpha = 0.99f),
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(32.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(ElectricCyan.copy(alpha = 0.14f))
                    .border(1.dp, ElectricCyan.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "Vault shield active",
                    tint = ElectricCyan,
                    modifier = Modifier.size(34.dp),
                )
            }
            Text(
                text = "Vault Shield Active",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
            )
            Text(
                text = "Anti-shoulder-surf blur conceals decrypted notes while inactive.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
        }
    }
}

@Composable
fun PendingUnlockDialog(
    action: PendingUnlockAction,
    errorMessage: String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var secret by remember(action) { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    val isCustomPin = action is PendingUnlockAction.OpenNote && action.note.lockMode == NoteLockMode.CUSTOM_PIN
    val title = when (action) {
        is PendingUnlockAction.OpenNote ->
            if (isCustomPin) "Enter Dedicated Note PIN" else "Master Vault Re-Authentication"
        is PendingUnlockAction.ReplaceBackup -> "Confirm Replace Restore"
        is PendingUnlockAction.ExportBackup -> "Verify Before Exporting"
    }
    val subtitle = when (action) {
        is PendingUnlockAction.OpenNote ->
            if (isCustomPin) {
                "Decrypt \"${action.note.title}\" using its separate PBKDF2-derived key."
            } else {
                "Confirm your Master Password to unmask \"${action.note.title}\"."
            }
        is PendingUnlockAction.ReplaceBackup ->
            "Enter your Master Password to overwrite local notes with ${action.inspection.noteCount} encrypted entries."
        is PendingUnlockAction.ExportBackup ->
            "Confirm your Master Password before exporting your encrypted .enc.json vault backup."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberSlateElevated,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Authentication required",
                tint = if (isCustomPin) CyberViolet else ElectricCyan,
                modifier = Modifier.size(28.dp),
            )
        },
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                OutlinedTextField(
                    value = secret,
                    onValueChange = { secret = it },
                    singleLine = true,
                    label = { Text(if (isCustomPin) "Note PIN" else "Master Password") },
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (isCustomPin) KeyboardType.NumberPassword else KeyboardType.Password,
                    ),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (visible) "Hide secret" else "Show secret",
                                tint = TextSecondary,
                            )
                        }
                    },
                    isError = !errorMessage.isNullOrBlank(),
                    supportingText = errorMessage?.let { msg ->
                        { Text(msg, color = VaultCrimson, style = MaterialTheme.typography.bodySmall) }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (isCustomPin) CyberViolet else ElectricCyan,
                        unfocusedBorderColor = ElectricCyanBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = ElectricCyan,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unlock_dialog_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(secret) },
                enabled = secret.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCustomPin) CyberViolet else ElectricCyan,
                    contentColor = ObsidianVoid,
                ),
                modifier = Modifier.testTag("unlock_dialog_confirm"),
            ) {
                val actionLabel = when (action) {
                    is PendingUnlockAction.ExportBackup -> "Verify & Export"
                    is PendingUnlockAction.ReplaceBackup -> "Verify & Replace"
                    is PendingUnlockAction.OpenNote -> "Decrypt & Unlock"
                }
                Text(actionLabel, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
    )
}

@Composable
fun BackupInspectionDialog(
    inspection: BackupInspection,
    onMerge: () -> Unit,
    onReplace: () -> Unit,
    onDismiss: () -> Unit,
) {
    val dateLabel = remember(inspection.exportedAt) {
        if (inspection.exportedAt > 0L) {
            SimpleDateFormat("MMM dd, yyyy · HH:mm", Locale.getDefault()).format(Date(inspection.exportedAt))
        } else {
            "Unknown timestamp"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberSlateElevated,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(
                imageVector = if (inspection.checksumValid) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = "Backup verification status",
                tint = if (inspection.checksumValid) VaultEmerald else VaultAmber,
                modifier = Modifier.size(30.dp),
            )
        },
        title = {
            Text("Encrypted Backup Verification", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = inspection.fileName,
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(12, ElectricCyanBorder, CyberSlateCard)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    VerifyRow("Integrity", if (inspection.checksumValid) "SHA-256 Verified" else "Checksum Mismatch",
                        if (inspection.checksumValid) VaultEmerald else VaultCrimson)
                    VerifyRow("Notes", "${inspection.noteCount} encrypted entries", TextPrimary)
                    VerifyRow("Categories", "${inspection.categoryCount} categories", TextPrimary)
                    VerifyRow("Schema", "v${inspection.schemaVersion} · AES-256-GCM", TextSecondary)
                    VerifyRow("Checksum", inspection.checksumHex, ElectricCyan)
                    VerifyRow("Exported", dateLabel, TextSecondary)
                    VerifyRow(
                        "Key Salt",
                        if (inspection.matchesCurrentVaultSalt) "Matches current vault" else "Different vault salt",
                        if (inspection.matchesCurrentVaultSalt) VaultEmerald else VaultAmber,
                    )
                }
                Text(
                    text = "Merge keeps the newest updatedAt version per note. Replace overwrites local storage after Master Password verification.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onReplace,
                    border = BorderStroke(1.dp, VaultAmber.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("backup_restore_replace"),
                ) {
                    Text("Replace", color = VaultAmber)
                }
                Button(
                    onClick = onMerge,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid),
                    modifier = Modifier.testTag("backup_restore_merge"),
                ) {
                    Text("Merge")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
    )
}

@Composable
private fun VerifyRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun FormatRelativeTime(timestamp: Long): String {
    return remember(timestamp) {
        val diff = System.currentTimeMillis() - timestamp
        when {
            diff < 60_000L -> "just now"
            diff < 3_600_000L -> "${diff / 60_000L}m ago"
            diff < 86_400_000L -> "${diff / 3_600_000L}h ago"
            else -> SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(timestamp))
        }
    }
}

@Composable
fun ChangeMasterPasswordDialog(
    passwordStrengthProvider: (String) -> Int,
    onConfirm: (currentPassword: String, newPassword: String, onResult: (String?) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var currentPw by remember { mutableStateOf("") }
    var newPw by remember { mutableStateOf("") }
    var confirmPw by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isWorking by remember { mutableStateOf(false) }
    val strength = remember(newPw) { passwordStrengthProvider(newPw) }

    AlertDialog(
        onDismissRequest = { if (!isWorking) onDismiss() },
        containerColor = CyberSlateElevated,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text("Change Master Password", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Generates a fresh PBKDF2 salt and re-encrypts all vault titles & standard notes with your new AES-256-GCM key.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                OutlinedTextField(
                    value = currentPw,
                    onValueChange = { currentPw = it; errorMsg = null },
                    singleLine = true,
                    label = { Text("Current Master Password") },
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (visible) "Hide password" else "Show password",
                                tint = TextSecondary,
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = ElectricCyanBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("change_pw_current"),
                )
                OutlinedTextField(
                    value = newPw,
                    onValueChange = { newPw = it; errorMsg = null },
                    singleLine = true,
                    label = { Text("New Master Password (min 6)") },
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = ElectricCyanBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("change_pw_new"),
                )
                val (strLabel, strColor) = when (strength) {
                    0 -> "Enter new password" to TextMuted
                    1 -> "Weak" to VaultCrimson
                    2 -> "Fair" to VaultAmber
                    3 -> "Strong" to ElectricCyan
                    else -> "Maximum Entropy" to VaultEmerald
                }
                Text("Strength: $strLabel", style = MaterialTheme.typography.labelSmall, color = strColor)
                OutlinedTextField(
                    value = confirmPw,
                    onValueChange = { confirmPw = it; errorMsg = null },
                    singleLine = true,
                    label = { Text("Confirm New Master Password") },
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberViolet,
                        unfocusedBorderColor = ElectricCyanBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("change_pw_confirm"),
                )
                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = VaultCrimson)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        currentPw.isEmpty() -> errorMsg = "Enter your current Master Password"
                        newPw.length < 6 -> errorMsg = "New password must be at least 6 characters"
                        newPw != confirmPw -> errorMsg = "New passwords do not match"
                        newPw == currentPw -> errorMsg = "Choose a different new password"
                        else -> {
                            isWorking = true
                            onConfirm(currentPw, newPw) { err ->
                                isWorking = false
                                if (err != null) errorMsg = err else onDismiss()
                            }
                        }
                    }
                },
                enabled = !isWorking,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid),
                modifier = Modifier.testTag("change_pw_submit"),
            ) {
                Text(if (isWorking) "Re-Encrypting…" else "Rotate Key", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isWorking) {
                Text("Cancel", color = TextSecondary)
            }
        },
    )
}

@Composable
fun DuressPinDialog(
    hasExistingPin: Boolean,
    onSetPin: (String) -> Unit,
    onClearPin: () -> Unit,
    onDismiss: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberSlateElevated,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = if (hasExistingPin) "Manage Duress Lock PIN" else "Set Decoy / Duress PIN",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "If entered on the lock screen instead of your Master Password, CipherVault opens a believable decoy workspace while keeping your real encrypted notes untouched and hidden.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it; errorMsg = null },
                    singleLine = true,
                    label = { Text("Duress PIN / Passcode (min 4)") },
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (visible) "Hide PIN" else "Show PIN",
                                tint = TextSecondary,
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VaultAmber,
                        unfocusedBorderColor = ElectricCyanBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("duress_pin_input"),
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { confirmPin = it; errorMsg = null },
                    singleLine = true,
                    label = { Text("Confirm Duress PIN") },
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VaultAmber,
                        unfocusedBorderColor = ElectricCyanBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("duress_pin_confirm"),
                )
                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = VaultCrimson)
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hasExistingPin) {
                    OutlinedButton(
                        onClick = {
                            onClearPin()
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, VaultCrimson.copy(alpha = 0.65f)),
                        modifier = Modifier.testTag("duress_pin_clear"),
                    ) {
                        Text("Remove", color = VaultCrimson)
                    }
                }
                Button(
                    onClick = {
                        when {
                            pin.trim().length < 4 -> errorMsg = "Duress PIN must be at least 4 characters"
                            pin != confirmPin -> errorMsg = "PINs do not match"
                            else -> {
                                onSetPin(pin)
                                onDismiss()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VaultAmber, contentColor = ObsidianVoid),
                    modifier = Modifier.testTag("duress_pin_save"),
                ) {
                    Text("Save PIN", fontWeight = FontWeight.SemiBold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
    )
}
