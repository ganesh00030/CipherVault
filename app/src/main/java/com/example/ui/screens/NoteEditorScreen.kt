package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.CategoryItem
import com.example.data.model.DecryptedNote
import com.example.data.model.NoteEnvelopeCodec
import com.example.data.model.NoteImageAttachment
import com.example.data.model.NoteLockMode
import com.example.data.model.NoteReminderConfig
import com.example.services.ImageAttachmentService
import com.example.ui.components.AmbientFrostedBackground
import com.example.ui.components.ChecklistEditorSection
import com.example.ui.components.ChecklistItemState
import com.example.ui.components.ImageAttachmentsSection
import com.example.ui.components.ReminderPickerSection
import com.example.ui.components.glassCard
import com.example.ui.components.isChecklistDominantBody
import com.example.ui.components.parseChecklistFromBody
import com.example.ui.components.rememberChecklistIdCounter
import com.example.ui.components.serializeChecklistToBody
import com.example.ui.viewmodel.EditorDraftSnapshot
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.ui.theme.CyberSlateCard
import com.example.ui.theme.CyberSlateElevated
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanBorder
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoSnippetStyle
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VaultAmber
import com.example.ui.theme.VaultCrimson
import com.example.ui.theme.VaultEmerald

private enum class EditorMode {
    WRITE,
    CHECKLIST,
    PREVIEW,
}

@Composable
fun NoteEditorScreen(
    note: DecryptedNote?,
    initialCustomPin: String?,
    categories: List<CategoryItem>,
    startAsChecklist: Boolean = false,
    onBack: () -> Unit,
    onSave: (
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
    ) -> Unit,
    onDelete: (String) -> Unit,
    onPermanentDelete: ((String) -> Unit)? = null,
    onArchiveToggle: ((String, Boolean) -> Unit)? = null,
    onRestore: ((String) -> Unit)? = null,
    onDraftChange: (EditorDraftSnapshot?) -> Unit = {},
    onAutoSaveDraft: (
        suspend (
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
        ) -> String?
    )? = null,
    onBeforeExternalPicker: () -> Unit = {},
    onAfterExternalPicker: () -> Unit = {},
    onMessage: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var draftExistingId by remember(note?.id) { mutableStateOf(note?.id?.takeIf { it.isNotBlank() }) }
    val initialCatId = note?.categoryId ?: categories.firstOrNull()?.id ?: "cat_personal"
    var title by remember(note?.id) { mutableStateOf(note?.title.orEmpty()) }
    var body by remember(note?.id) { mutableStateOf(note?.body.orEmpty()) }
    var selectedCategoryId by remember(note?.id) { mutableStateOf(initialCatId) }
    var isPinned by remember(note?.id) { mutableStateOf(note?.isPinned ?: false) }
    var lockMode by remember(note?.id) { mutableStateOf(note?.lockMode ?: NoteLockMode.NONE) }
    var customPin by remember(note?.id) { mutableStateOf(initialCustomPin.orEmpty()) }
    var images by remember(note?.id) { mutableStateOf(note?.images.orEmpty()) }
    var reminder by remember(note?.id) { mutableStateOf(note?.reminder) }
    var isLoadingImage by remember { mutableStateOf(false) }

    var savedTitle by remember(note?.id) { mutableStateOf(note?.title.orEmpty()) }
    var savedBody by remember(note?.id) { mutableStateOf(note?.body.orEmpty()) }
    var savedCategoryId by remember(note?.id) { mutableStateOf(initialCatId) }
    var savedIsPinned by remember(note?.id) { mutableStateOf(note?.isPinned ?: false) }
    var savedLockMode by remember(note?.id) { mutableStateOf(note?.lockMode ?: NoteLockMode.NONE) }
    var savedCustomPin by remember(note?.id) { mutableStateOf(initialCustomPin.orEmpty()) }
    var savedImages by remember(note?.id) { mutableStateOf(note?.images.orEmpty()) }
    var savedReminder by remember(note?.id) { mutableStateOf(note?.reminder) }
    var autoSaveStatus by remember(note?.id) { mutableStateOf("") }
    var showUnsavedDialog by remember { mutableStateOf(false) }

    val isArchived = note?.isArchived == true
    val isTrashed = (note?.trashedAt ?: 0L) > 0L
    val hasContent = title.isNotBlank() || body.isNotBlank() || images.isNotEmpty() || reminder != null
    val isDirty = title != savedTitle ||
        body != savedBody ||
        selectedCategoryId != savedCategoryId ||
        isPinned != savedIsPinned ||
        lockMode != savedLockMode ||
        (lockMode == NoteLockMode.CUSTOM_PIN && customPin != savedCustomPin) ||
        images != savedImages ||
        reminder != savedReminder

    val handleBackAttempt: () -> Unit = {
        if (isDirty && hasContent && !isTrashed) {
            showUnsavedDialog = true
        } else {
            onBack()
        }
    }

    BackHandler { handleBackAttempt() }

    var editorMode by remember(note?.id, startAsChecklist) {
        mutableStateOf(
            when {
                startAsChecklist -> EditorMode.CHECKLIST
                isChecklistDominantBody(note?.body.orEmpty()) -> EditorMode.CHECKLIST
                else -> EditorMode.WRITE
            },
        )
    }

    val nextChecklistId = rememberChecklistIdCounter()
    val checklistItems = remember(note?.id) { mutableStateListOf<ChecklistItemState>() }
    var checklistExtraLines by remember(note?.id) { mutableStateOf<List<String>>(emptyList()) }

    val syncChecklistFromBody: () -> Unit = {
        val parsed = parseChecklistFromBody(body, nextChecklistId)
        checklistExtraLines = parsed.extraLines
        checklistItems.clear()
        checklistItems.addAll(parsed.items)
    }

    val syncBodyFromChecklist: () -> Unit = {
        body = serializeChecklistToBody(checklistExtraLines, checklistItems)
    }

    LaunchedEffect(note?.id, startAsChecklist) {
        if (editorMode == EditorMode.CHECKLIST) {
            syncChecklistFromBody()
        }
    }

    // Zero-permission Android Photo Picker for encrypted image attachments
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        onAfterExternalPicker()
        if (uri != null) {
            if (images.size >= NoteEnvelopeCodec.MAX_ATTACHMENTS_PER_NOTE) {
                onMessage("Maximum ${NoteEnvelopeCodec.MAX_ATTACHMENTS_PER_NOTE} images per note")
                return@rememberLauncherForActivityResult
            }
            scope.launch {
                isLoadingImage = true
                ImageAttachmentService.loadAndCompress(context, uri)
                    .onSuccess { attachment ->
                        images = images + attachment
                        onMessage("Image attached (will encrypt on save)")
                    }
                    .onFailure { err ->
                        onMessage(err.message ?: "Unable to attach image")
                    }
                isLoadingImage = false
            }
        }
    }

    // Runtime notification permission launcher for Android 13+ recurring reminders
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onAfterExternalPicker()
        if (!granted) {
            onMessage("Enable notifications in Settings to receive recurring reminders")
        }
    }

    val ensureNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                onBeforeExternalPicker()
                try {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } catch (_: Throwable) {
                    onAfterExternalPicker()
                }
            }
        }
    }

    var showLockPicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var pinValidationError by remember { mutableStateOf<String?>(null) }

    val wordCount = remember(body) {
        body.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
    }
    val doneChecklistCount = checklistItems.count { it.checked }
    val targetCategoryAccent = remember(selectedCategoryId, categories) {
        val hex = categories.firstOrNull { it.id == selectedCategoryId }?.colorHex
        if (hex != null) Color(hex) else ElectricCyan
    }
    val activeCategoryAccent by animateColorAsState(
        targetValue = targetCategoryAccent,
        animationSpec = tween(durationMillis = 420),
        label = "editor_category_accent",
    )

    DisposableEffect(Unit) {
        onDispose { onDraftChange(null) }
    }

    LaunchedEffect(
        draftExistingId,
        title,
        body,
        selectedCategoryId,
        isPinned,
        lockMode,
        customPin,
        images,
        reminder,
        isDirty,
    ) {
        onDraftChange(
            EditorDraftSnapshot(
                existingId = draftExistingId,
                title = title,
                body = body,
                categoryId = selectedCategoryId,
                isPinned = isPinned,
                lockMode = lockMode,
                customPin = if (lockMode == NoteLockMode.CUSTOM_PIN) customPin else null,
                existingCreatedAt = note?.createdAt,
                images = images,
                reminder = reminder,
                isDirty = isDirty && !isTrashed,
            ),
        )
    }

    LaunchedEffect(
        draftExistingId,
        title,
        body,
        selectedCategoryId,
        isPinned,
        lockMode,
        customPin,
        images,
        reminder,
        isDirty,
    ) {
        if (!isDirty || !hasContent || isTrashed || onAutoSaveDraft == null) return@LaunchedEffect
        if (lockMode == NoteLockMode.CUSTOM_PIN && customPin.length < 4) return@LaunchedEffect
        delay(2500L)
        autoSaveStatus = "Saving…"
        val snapTitle = title
        val snapBody = body
        val snapCat = selectedCategoryId
        val snapPinned = isPinned
        val snapMode = lockMode
        val snapPin = customPin
        val snapImages = images
        val snapReminder = reminder
        val savedId = onAutoSaveDraft(
            draftExistingId,
            snapTitle,
            snapBody,
            snapCat,
            snapPinned,
            snapMode,
            if (snapMode == NoteLockMode.CUSTOM_PIN) snapPin else null,
            note?.createdAt,
            snapImages,
            snapReminder,
        )
        if (savedId != null) {
            draftExistingId = savedId
            savedTitle = snapTitle
            savedBody = snapBody
            savedCategoryId = snapCat
            savedIsPinned = snapPinned
            savedLockMode = snapMode
            savedCustomPin = snapPin
            savedImages = snapImages
            savedReminder = snapReminder
            autoSaveStatus = "Auto-saved"
        } else {
            autoSaveStatus = ""
        }
    }

    val performSave: () -> Unit = {
        if (lockMode == NoteLockMode.CUSTOM_PIN && customPin.length < 4) {
            pinValidationError = "Set a PIN with at least 4 characters for Dedicated PIN mode"
            showLockPicker = true
        } else {
            pinValidationError = null
            onSave(
                draftExistingId,
                title,
                body,
                selectedCategoryId,
                isPinned,
                lockMode,
                if (lockMode == NoteLockMode.CUSTOM_PIN) customPin else null,
                note?.createdAt,
                images,
                reminder,
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientFrostedBackground(accentColor = activeCategoryAccent)
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(activeCategoryAccent.copy(alpha = 0.14f))
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = handleBackAttempt,
                        modifier = Modifier.testTag("editor_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to dashboard",
                            tint = TextPrimary,
                        )
                    }
                    Column {
                        Text(
                            text = when {
                                draftExistingId == null && (startAsChecklist || editorMode == EditorMode.CHECKLIST) -> "New Checklist"
                                draftExistingId == null -> "New Encrypted Note"
                                isTrashed -> "Trashed Note"
                                else -> "Edit Note"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        val tierLabel = when (lockMode) {
                            NoteLockMode.NONE -> "AES-256-GCM"
                            NoteLockMode.MASTER_KEY -> "Master Lock"
                            NoteLockMode.CUSTOM_PIN -> "Dedicated PIN"
                        }
                        val statusSuffix = when {
                            autoSaveStatus.isNotEmpty() -> " · $autoSaveStatus"
                            isDirty && hasContent -> " · Unsaved"
                            else -> ""
                        }
                        Text(
                            text = "$tierLabel$statusSuffix",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (lockMode == NoteLockMode.NONE) ElectricCyan else CyberViolet,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { isPinned = !isPinned },
                        modifier = Modifier.testTag("editor_pin_toggle"),
                    ) {
                        Icon(
                            imageVector = if (isPinned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = if (isPinned) "Remove from favorites" else "Add to favorites",
                            tint = if (isPinned) VaultAmber else TextMuted,
                        )
                    }
                    IconButton(
                        onClick = { showLockPicker = true },
                        modifier = Modifier.testTag("editor_lock_mode_button"),
                    ) {
                        Icon(
                            imageVector = if (lockMode == NoteLockMode.NONE) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            contentDescription = "Configure note lock mode",
                            tint = if (lockMode == NoteLockMode.NONE) TextSecondary else CyberViolet,
                        )
                    }
                    val currentNoteId = draftExistingId
                    if (currentNoteId != null && !isTrashed && onArchiveToggle != null) {
                        IconButton(
                            onClick = {
                                onArchiveToggle(currentNoteId, !isArchived)
                                onBack()
                            },
                            modifier = Modifier.testTag("editor_archive_button"),
                        ) {
                            Icon(
                                imageVector = if (isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                contentDescription = if (isArchived) "Unarchive note" else "Archive note",
                                tint = TextSecondary,
                            )
                        }
                    }
                    if (currentNoteId != null && isTrashed && onRestore != null) {
                        IconButton(
                            onClick = {
                                onRestore(currentNoteId)
                                onBack()
                            },
                            modifier = Modifier.testTag("editor_restore_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestoreFromTrash,
                                contentDescription = "Restore note from Trash",
                                tint = VaultEmerald,
                            )
                        }
                    }
                    if (currentNoteId != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("editor_delete_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = if (isTrashed) "Delete note forever" else "Move note to Trash",
                                tint = VaultCrimson,
                            )
                        }
                    }
                    IconButton(
                        onClick = performSave,
                        modifier = Modifier.testTag("editor_save_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Encrypt and save note",
                            tint = VaultEmerald,
                        )
                    }
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E1526).copy(alpha = 0.78f))
                    .windowInsetsPadding(
                        WindowInsets.navigationBars
                            .union(WindowInsets.ime)
                            .only(WindowInsetsSides.Bottom)
                            .union(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
                    ),
            ) {
                HorizontalDivider(color = HairlineDivider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        when (editorMode) {
                            EditorMode.WRITE -> {
                                IconButton(
                                    onClick = { body = "$body\n# Heading" },
                                ) {
                                    Icon(Icons.Rounded.Title, contentDescription = "Insert heading", tint = TextSecondary, modifier = Modifier.size(20.dp))
                                }
                                IconButton(
                                    onClick = { body = "$body **bold**" },
                                ) {
                                    Icon(Icons.Rounded.FormatBold, contentDescription = "Insert bold text", tint = TextSecondary, modifier = Modifier.size(20.dp))
                                }
                                IconButton(
                                    onClick = { body = if (body.isEmpty()) "- [ ] Task" else "$body\n- [ ] Task" },
                                ) {
                                    Icon(Icons.Rounded.CheckBox, contentDescription = "Insert checklist item", tint = activeCategoryAccent, modifier = Modifier.size(20.dp))
                                }
                                IconButton(
                                    onClick = { body = if (body.isEmpty()) "```\ncode\n```" else "$body\n```\ncode\n```" },
                                ) {
                                    Icon(Icons.Rounded.Code, contentDescription = "Insert code block", tint = CyberViolet, modifier = Modifier.size(20.dp))
                                }
                                IconButton(
                                    onClick = { body = if (body.isEmpty()) "- Item" else "$body\n- Item" },
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = "Insert bullet item", tint = TextSecondary, modifier = Modifier.size(20.dp))
                                }
                            }
                            EditorMode.CHECKLIST -> {
                                Text(
                                    text = "$doneChecklistCount/${checklistItems.size} checked · Add items above",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = activeCategoryAccent,
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }
                            EditorMode.PREVIEW -> {
                                Text(
                                    text = "Tap checkboxes to toggle",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = activeCategoryAccent,
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = "$wordCount words · ${body.length} ch",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Category selector strip
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                items(categories, key = { it.id }) { cat ->
                    val accent = Color(cat.colorHex)
                    val selected = cat.id == selectedCategoryId
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategoryId = cat.id },
                        label = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(accent),
                                )
                                Text(cat.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CyberSlateCard,
                            labelColor = TextSecondary,
                            selectedContainerColor = accent.copy(alpha = 0.22f),
                            selectedLabelColor = accent,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = ElectricCyanBorder,
                            selectedBorderColor = accent,
                        ),
                    )
                }
            }

            // Title input
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = {
                    Text(
                        if (editorMode == EditorMode.CHECKLIST) "Checklist title…" else "Encrypted note title…",
                        color = TextMuted,
                    )
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = activeCategoryAccent.copy(alpha = 0.14f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.06f),
                    focusedBorderColor = activeCategoryAccent,
                    unfocusedBorderColor = activeCategoryAccent.copy(alpha = 0.30f),
                    cursorColor = activeCategoryAccent,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_title_input"),
            )

            // Write / Checklist / Preview 3-tab segmented bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ModeSegmentButton(
                    label = "Write",
                    icon = Icons.Rounded.Edit,
                    selected = editorMode == EditorMode.WRITE,
                    accent = activeCategoryAccent,
                    onClick = { editorMode = EditorMode.WRITE },
                    modifier = Modifier.weight(1f),
                    testTag = "editor_mode_write",
                )
                ModeSegmentButton(
                    label = "Checklist",
                    icon = Icons.Rounded.Checklist,
                    selected = editorMode == EditorMode.CHECKLIST,
                    accent = activeCategoryAccent,
                    onClick = {
                        if (editorMode != EditorMode.CHECKLIST) {
                            syncChecklistFromBody()
                        }
                        editorMode = EditorMode.CHECKLIST
                    },
                    modifier = Modifier.weight(1.1f),
                    testTag = "editor_mode_checklist",
                )
                ModeSegmentButton(
                    label = "Preview",
                    icon = Icons.Rounded.Visibility,
                    selected = editorMode == EditorMode.PREVIEW,
                    accent = activeCategoryAccent,
                    onClick = { editorMode = EditorMode.PREVIEW },
                    modifier = Modifier.weight(1f),
                    testTag = "editor_mode_preview",
                )
            }

            when (editorMode) {
                EditorMode.CHECKLIST -> {
                    ChecklistEditorSection(
                        items = checklistItems,
                        extraLines = checklistExtraLines,
                        accentColor = activeCategoryAccent,
                        onToggleItem = { id ->
                            val idx = checklistItems.indexOfFirst { it.id == id }
                            if (idx != -1) {
                                checklistItems[idx] = checklistItems[idx].copy(checked = !checklistItems[idx].checked)
                                syncBodyFromChecklist()
                            }
                        },
                        onUpdateItemText = { id, newText ->
                            val idx = checklistItems.indexOfFirst { it.id == id }
                            if (idx != -1) {
                                checklistItems[idx] = checklistItems[idx].copy(text = newText)
                                syncBodyFromChecklist()
                            }
                        },
                        onRemoveItem = { id ->
                            checklistItems.removeAll { it.id == id }
                            syncBodyFromChecklist()
                        },
                        onAddItem = { text ->
                            checklistItems.add(
                                ChecklistItemState(
                                    id = nextChecklistId(),
                                    text = text,
                                    checked = false,
                                ),
                            )
                            syncBodyFromChecklist()
                        },
                        onClearCompleted = {
                            checklistItems.removeAll { it.checked }
                            syncBodyFromChecklist()
                        },
                    )
                }

                EditorMode.PREVIEW -> {
                    MarkdownInteractivePreview(
                        markdown = body,
                        onToggleChecklistLine = { lineIndex ->
                            val lines = body.split("\n").toMutableList()
                            val line = lines.getOrNull(lineIndex) ?: return@MarkdownInteractivePreview
                            lines[lineIndex] = when {
                                line.trimStart().startsWith("- [ ] ") -> line.replaceFirst("- [ ] ", "- [x] ")
                                line.trimStart().startsWith("- [x] ", ignoreCase = true) ->
                                    line.replaceFirst(Regex("- \\[[xX]] "), "- [ ] ")
                                else -> line
                            }
                            body = lines.joinToString("\n")
                        },
                    )
                }

                EditorMode.WRITE -> {
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        placeholder = {
                            Text(
                                "Write notes, Markdown headings (#), checklists (- [ ]), or ```code blocks```…",
                                color = TextMuted,
                            )
                        },
                        textStyle = MonoSnippetStyle.copy(color = TextPrimary),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = activeCategoryAccent.copy(alpha = 0.10f),
                            unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                            focusedBorderColor = activeCategoryAccent,
                            unfocusedBorderColor = activeCategoryAccent.copy(alpha = 0.25f),
                            cursorColor = activeCategoryAccent,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        minLines = 10,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_body_input"),
                    )
                }
            }

            // Encrypted Image Attachments (zero-permission Android Photo Picker)
            ImageAttachmentsSection(
                images = images,
                isLoadingImage = isLoadingImage,
                accentColor = activeCategoryAccent,
                onAddImageClick = {
                    onBeforeExternalPicker()
                    try {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    } catch (_: Throwable) {
                        onAfterExternalPicker()
                        onMessage("Unable to open photo picker")
                    }
                },
                onRemoveImage = { id ->
                    images = images.filterNot { it.id == id }
                },
            )

            // Recurring Reminder Scheduler
            ReminderPickerSection(
                reminder = reminder,
                accentColor = activeCategoryAccent,
                onReminderChange = { reminder = it },
                onEnsureNotificationPermission = ensureNotificationPermission,
            )

            Spacer(Modifier.height(16.dp))
        }
        }
    }

    if (showLockPicker) {
        AlertDialog(
            onDismissRequest = { showLockPicker = false },
            containerColor = CyberSlateElevated,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text("Individual Note Lock Tier", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NoteLockMode.entries.forEach { mode ->
                        val selected = mode == lockMode
                        val accent = if (mode == NoteLockMode.CUSTOM_PIN) CyberViolet else ElectricCyan
                        Surface(
                            onClick = {
                                lockMode = mode
                                pinValidationError = null
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) accent.copy(alpha = 0.14f) else CyberSlateCard,
                            border = BorderStroke(1.dp, if (selected) accent else ElectricCyanBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) accent else TextPrimary,
                                )
                                Text(
                                    text = mode.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }

                    if (lockMode == NoteLockMode.CUSTOM_PIN) {
                        OutlinedTextField(
                            value = customPin,
                            onValueChange = {
                                customPin = it
                                pinValidationError = null
                            },
                            singleLine = true,
                            label = { Text("Dedicated Note PIN (min. 4)") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            isError = pinValidationError != null,
                            supportingText = pinValidationError?.let { msg ->
                                { Text(msg, color = VaultCrimson) }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyberViolet,
                                unfocusedBorderColor = ElectricCyanBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_note_pin_input"),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (lockMode == NoteLockMode.CUSTOM_PIN && customPin.length < 4) {
                            pinValidationError = "PIN must be at least 4 digits/chars"
                        } else {
                            showLockPicker = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid),
                ) {
                    Text("Apply")
                }
            },
        )
    }

    val deleteNoteId = draftExistingId
    if (showDeleteConfirm && deleteNoteId != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = CyberSlateElevated,
            title = {
                Text(
                    text = if (isTrashed) "Delete Permanently?" else "Move to Trash?",
                    color = TextPrimary,
                )
            },
            text = {
                Text(
                    text = if (isTrashed) {
                        "This permanently erases the encrypted note from your vault and cannot be undone."
                    } else {
                        "Moved to Trash with 30-day recovery before automatic deletion."
                    },
                    color = TextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        if (isTrashed && onPermanentDelete != null) {
                            onPermanentDelete(deleteNoteId)
                            onBack()
                        } else {
                            onDelete(deleteNoteId)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VaultCrimson, contentColor = TextPrimary),
                    modifier = Modifier.testTag("confirm_delete_note_button"),
                ) {
                    Text(if (isTrashed) "Delete Forever" else "Move to Trash")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
        )
    }

    if (showUnsavedDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedDialog = false },
            containerColor = CyberSlateElevated,
            title = { Text("Save Changes?", color = TextPrimary) },
            text = {
                Text(
                    text = "You have unsaved edits in this encrypted note. Save before leaving?",
                    color = TextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUnsavedDialog = false
                        performSave()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VaultEmerald, contentColor = ObsidianVoid),
                    modifier = Modifier.testTag("unsaved_save_button"),
                ) {
                    Text("Save & Exit")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            showUnsavedDialog = false
                            onBack()
                        },
                        modifier = Modifier.testTag("unsaved_discard_button"),
                    ) {
                        Text("Discard", color = VaultCrimson)
                    }
                    TextButton(onClick = { showUnsavedDialog = false }) {
                        Text("Keep Editing", color = TextSecondary)
                    }
                }
            },
        )
    }
}

@Composable
private fun ModeSegmentButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f),
        border = BorderStroke(1.dp, if (selected) accent else accent.copy(alpha = 0.22f)),
        modifier = modifier.testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else TextSecondary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MarkdownInteractivePreview(
    markdown: String,
    onToggleChecklistLine: (Int) -> Unit,
) {
    val lines = remember(markdown) { markdown.split("\n") }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(16, ElectricCyanBorder, CyberSlateCard.copy(alpha = 0.85f))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (markdown.isBlank()) {
            Text("Nothing to preview yet.", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
            return@Column
        }

        var inCodeBlock = false
        val codeBuffer = StringBuilder()

        lines.forEachIndexed { index, raw ->
            val trimmed = raw.trim()
            if (trimmed.startsWith("```")) {
                if (!inCodeBlock) {
                    inCodeBlock = true
                    codeBuffer.clear()
                } else {
                    inCodeBlock = false
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF060A13))
                            .border(1.dp, CyberViolet.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .padding(12.dp),
                    ) {
                        Text(
                            text = codeBuffer.toString().trimEnd(),
                            style = MonoSnippetStyle.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = ElectricCyan,
                        )
                    }
                }
                return@forEachIndexed
            }

            if (inCodeBlock) {
                codeBuffer.appendLine(raw)
                return@forEachIndexed
            }

            when {
                trimmed.startsWith("# ") -> Text(
                    text = trimmed.removePrefix("# "),
                    style = MaterialTheme.typography.headlineMedium,
                    color = ElectricCyan,
                )
                trimmed.startsWith("## ") -> Text(
                    text = trimmed.removePrefix("## "),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                trimmed.startsWith("- [x] ", ignoreCase = true) || trimmed.startsWith("- [ ] ") -> {
                    val checked = trimmed.startsWith("- [x] ", ignoreCase = true)
                    val label = trimmed.substring(6)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleChecklistLine(index) }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                            contentDescription = if (checked) "Completed" else "Incomplete",
                            tint = if (checked) VaultEmerald else TextMuted,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (checked) TextMuted else TextPrimary,
                            textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                        )
                    }
                }
                trimmed.startsWith("- ") -> Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text("•", color = ElectricCyan, fontWeight = FontWeight.Bold)
                    Text(
                        text = trimmed.removePrefix("- ").replace("**", ""),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary,
                    )
                }
                trimmed.isEmpty() -> Spacer(Modifier.height(4.dp))
                else -> Text(
                    text = raw.replace("**", "").replace("`", ""),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                )
            }
        }
    }
}
