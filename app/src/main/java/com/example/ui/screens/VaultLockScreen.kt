package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CryptoSpecs
import com.example.ui.components.glassCard
import com.example.ui.theme.CyberSlateCard
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanBorder
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VaultAmber
import com.example.ui.theme.VaultCrimson
import com.example.ui.theme.VaultEmerald

@Composable
fun VaultLockScreen(
    isInitialized: Boolean,
    isAuthenticating: Boolean,
    authError: String?,
    canUseBiometricUnlock: Boolean,
    autoPromptBiometric: Boolean,
    biometricStatusMessage: String,
    passwordStrengthProvider: (String) -> Int,
    onCreateVault: (String, String) -> Unit,
    onUnlockPassword: (String) -> Unit,
    onUnlockBiometric: () -> Unit,
    onClearError: () -> Unit,
) {
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var hasAutoPromptedBiometric by remember { mutableStateOf(false) }
    val strength = remember(password) { passwordStrengthProvider(password) }

    androidx.compose.runtime.LaunchedEffect(isInitialized, canUseBiometricUnlock, autoPromptBiometric) {
        if (isInitialized && canUseBiometricUnlock && autoPromptBiometric && !hasAutoPromptedBiometric) {
            hasAutoPromptedBiometric = true
            onUnlockBiometric()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        Image(
            painter = painterResource(id = R.drawable.vault_obsidian_bg_1797833777940),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.75f),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianVoid.copy(alpha = 0.25f),
                            ObsidianVoid.copy(alpha = 0.72f),
                            ObsidianVoid.copy(alpha = 0.94f),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(tween(400)) + slideInVertically { it / 6 },
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 460.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .border(
                                width = 1.5.dp,
                                brush = Brush.linearGradient(listOf(ElectricCyan, CyberViolet)),
                                shape = RoundedCornerShape(24.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ciphervault_uploaded_icon),
                            contentDescription = "CipherVault emblem",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    Spacer(Modifier.height(20.dp))

                    Text(
                        text = "CipherVault",
                        style = MaterialTheme.typography.displayLarge,
                        color = TextPrimary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isInitialized) {
                            "Zero-Knowledge Vault Locked"
                        } else {
                            "Create Your Master Encryption Key"
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ElectricCyan.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "${CryptoSpecs.CIPHER_ALGORITHM} · ${CryptoSpecs.PBKDF2_ITERATIONS / 1000}K PBKDF2",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan,
                            )
                        }
                    }

                    Spacer(Modifier.height(28.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassCard(22, ElectricCyanBorder, CyberSlateCard.copy(alpha = 0.85f))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                onClearError()
                            },
                            label = { Text(if (isInitialized) "Master Password" else "New Master Password") },
                            placeholder = { Text("Min. 6 characters", color = TextMuted) },
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                        tint = TextSecondary,
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = if (isInitialized) ImeAction.Done else ImeAction.Next,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (isInitialized && !isAuthenticating) {
                                        onUnlockPassword(password)
                                    }
                                },
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricCyan,
                                unfocusedBorderColor = ElectricCyanBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = ElectricCyan,
                                unfocusedLabelColor = TextSecondary,
                                cursorColor = ElectricCyan,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("master_password_input"),
                        )

                        if (!isInitialized) {
                            PasswordStrengthMeter(strength = strength)

                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = {
                                    confirmPassword = it
                                    onClearError()
                                },
                                label = { Text("Confirm Master Password") },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = CyberViolet,
                                    )
                                },
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (!isAuthenticating) {
                                            onCreateVault(password, confirmPassword)
                                        }
                                    },
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CyberViolet,
                                    unfocusedBorderColor = ElectricCyanBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedLabelColor = CyberViolet,
                                    unfocusedLabelColor = TextSecondary,
                                    cursorColor = CyberViolet,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("confirm_password_input"),
                            )
                        }

                        if (!authError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = VaultCrimson.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, VaultCrimson.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = authError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VaultCrimson,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (isInitialized) {
                                    onUnlockPassword(password)
                                } else {
                                    onCreateVault(password, confirmPassword)
                                }
                            },
                            enabled = !isAuthenticating && password.isNotEmpty() &&
                                (isInitialized || confirmPassword.isNotEmpty()),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = ObsidianVoid,
                                disabledContainerColor = ElectricCyan.copy(alpha = 0.25f),
                                disabledContentColor = TextMuted,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("vault_unlock_button"),
                        ) {
                            if (isAuthenticating) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = ObsidianVoid,
                                    modifier = Modifier.size(20.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = if (isInitialized) Icons.Rounded.LockOpen else Icons.Rounded.Shield,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    text = if (isInitialized) "Unlock Vault" else "Initialize Encrypted Vault",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }

                        if (isInitialized && canUseBiometricUnlock) {
                            OutlinedButton(
                                onClick = onUnlockBiometric,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, CyberViolet.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("biometric_unlock_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fingerprint,
                                    contentDescription = "Unlock with biometrics",
                                    tint = CyberViolet,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    text = "Biometric Unlock",
                                    color = CyberViolet,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = if (isInitialized) {
                            "Keys are derived in RAM only and purged on lock. $biometricStatusMessage."
                        } else {
                            "Your Master Password is never stored or uploaded. Keep a safe copy — lost passwords cannot be recovered."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PasswordStrengthMeter(strength: Int) {
    val (label, color) = when (strength) {
        0 -> "Enter password" to TextMuted
        1 -> "Weak" to VaultCrimson
        2 -> "Fair" to VaultAmber
        3 -> "Strong" to ElectricCyan
        else -> "Maximum Entropy" to VaultEmerald
    }
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (i in 1..4) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(if (i <= strength) color else Color.White.copy(alpha = 0.1f)),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Key Strength", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text(label, style = MaterialTheme.typography.labelSmall, color = color)
        }
    }
}
