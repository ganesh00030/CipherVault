package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoryItem
import com.example.data.model.FilterKeys
import com.example.data.model.NoteLockMode
import com.example.data.model.NoteSummary
import com.example.data.model.SortOption
import com.example.data.model.ViewMode
import com.example.services.SearchMatchInfo
import com.example.ui.components.AmbientFrostedBackground
import com.example.ui.components.FormatRelativeTime
import com.example.ui.components.SearchStatusBar
import com.example.ui.components.SyncStatusPill
import com.example.ui.components.buildHighlightedText
import com.example.ui.components.formatReminderBadge
import com.example.ui.components.frostedGlassCard
import com.example.ui.components.glassCard
import com.example.ui.theme.CyberSlateCard
import com.example.ui.theme.CyberSlateElevated
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanBorder
import com.example.ui.theme.ElectricCyanBorderStrong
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DashboardScreen(
    state: VaultUiState,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onSortChange: (SortOption) -> Unit,
    onViewModeChange: (ViewMode) -> Unit,
    onOpenNewNote: () -> Unit,
    onOpenNewChecklist: () -> Unit,
    onOpenNote: (NoteSummary) -> Unit,
    onLockVault: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCategoryManager: () -> Unit,
    onInsertSampleNote: () -> Unit,
    onSyncPillClick: () -> Unit,
    onGoogleSignInClick: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleSelectNote: (String) -> Unit = {},
    onSelectAll: () -> Unit = {},
    onClearSelection: () -> Unit = {},
    onBulkStar: () -> Unit = {},
    onBulkArchive: (Boolean) -> Unit = {},
    onBulkTrash: () -> Unit = {},
    onBulkRestore: () -> Unit = {},
    onBulkMoveCategory: (String) -> Unit = {},
    onBulkPermanentDelete: () -> Unit = {},
    onEmptyTrash: () -> Unit = {},
    onRestoreNote: (String) -> Unit = {},
    onPermanentDeleteNote: (String) -> Unit = {},
    onArchiveNote: (String, Boolean) -> Unit = { _, _ -> },
    onToggleSearchAllFolders: () -> Unit = {},
) {
    val isSelectionMode = state.selectedNoteIds.isNotEmpty()
    val focusManager = LocalFocusManager.current
    var isSearchOpen by remember { mutableStateOf(state.searchQuery.isNotEmpty()) }
    val searchFocusRequester = remember { FocusRequester() }
    var searchFieldValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = state.searchQuery,
                selection = TextRange(state.searchQuery.length),
            ),
        )
    }
    val pendingSearchEchoes = remember { ArrayDeque<String>() }

    val dispatchSearchText: (String) -> Unit = { nextText ->
        if (pendingSearchEchoes.lastOrNull() != nextText) {
            pendingSearchEchoes.addLast(nextText)
            while (pendingSearchEchoes.size > 32) {
                pendingSearchEchoes.removeFirst()
            }
        }
        onSearchChange(nextText)
    }

    val applyProgrammaticSearch: (String) -> Unit = { nextText ->
        searchFieldValue = TextFieldValue(
            text = nextText,
            selection = TextRange(nextText.length),
        )
        dispatchSearchText(nextText)
    }

    LaunchedEffect(state.searchQuery) {
        val incoming = state.searchQuery
        val matchIdx = pendingSearchEchoes.indexOfFirst { it == incoming }
        if (matchIdx != -1) {
            repeat(matchIdx + 1) { pendingSearchEchoes.removeFirst() }
        } else if (incoming != searchFieldValue.text) {
            searchFieldValue = TextFieldValue(
                text = incoming,
                selection = TextRange(incoming.length),
            )
        }
    }

    BackHandler(enabled = isSelectionMode) { onClearSelection() }
    BackHandler(enabled = !isSelectionMode && isSearchOpen) {
        isSearchOpen = false
        if (searchFieldValue.text.isNotEmpty() || state.searchQuery.isNotEmpty()) {
            applyProgrammaticSearch("")
        }
    }
    LaunchedEffect(isSearchOpen) {
        if (isSearchOpen) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    var sortMenuExpanded by remember { mutableStateOf(false) }
    var viewMenuExpanded by remember { mutableStateOf(false) }
    var moveCatMenuExpanded by remember { mutableStateOf(false) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }
    var showBulkPermanentDeleteConfirm by remember { mutableStateOf(false) }
    var selectedDetailNoteId by remember { mutableStateOf<String?>(null) }

    val catLookup = remember(state.categories) { state.categories.associateBy { it.id } }
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val isTrashView = state.selectedCategoryId == FilterKeys.TRASH
    val isArchiveView = state.selectedCategoryId == FilterKeys.ARCHIVE

    val targetAccent = remember(state.selectedCategoryId, catLookup) {
        when (state.selectedCategoryId) {
            null -> ElectricCyan
            FilterKeys.FAVORITES -> VaultAmber
            FilterKeys.REMINDERS -> VaultAmber
            FilterKeys.ATTACHMENTS -> ElectricCyan
            FilterKeys.ARCHIVE -> CyberViolet
            FilterKeys.TRASH -> VaultCrimson
            else -> catLookup[state.selectedCategoryId]?.let { Color(it.colorHex) } ?: ElectricCyan
        }
    }
    val activeAccent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 420),
        label = "dashboard_category_accent",
    )

    Scaffold(
        containerColor = ObsidianVoid,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                ),
            ) {
                Surface(
                    onClick = onOpenNewChecklist,
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF121C30).copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.65f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier.testTag("new_checklist_fab"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Checklist,
                            contentDescription = "Create encrypted checklist",
                            tint = activeAccent,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Checklist",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                        )
                    }
                }
                ExtendedFloatingActionButton(
                    onClick = onOpenNewNote,
                    containerColor = activeAccent,
                    contentColor = ObsidianVoid,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("new_note_fab"),
                    icon = { Icon(Icons.Rounded.Add, contentDescription = "Create encrypted note") },
                    text = { Text("New Note", fontWeight = FontWeight.SemiBold) },
                )
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            AmbientFrostedBackground(accentColor = activeAccent)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
            ) {
            // Top bar or Contextual Multi-Select Bar
            if (isSelectionMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(activeAccent.copy(alpha = 0.16f))
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                        .padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onClearSelection, modifier = Modifier.testTag("bulk_clear_button")) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear selection", tint = TextPrimary)
                        }
                        Text(
                            text = "${state.selectedNoteIds.size} selected",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onSelectAll, modifier = Modifier.testTag("bulk_select_all_button")) {
                            Icon(Icons.Rounded.SelectAll, contentDescription = "Select all notes", tint = ElectricCyan)
                        }
                        if (isTrashView) {
                            IconButton(onClick = onBulkRestore, modifier = Modifier.testTag("bulk_restore_button")) {
                                Icon(Icons.Rounded.RestoreFromTrash, contentDescription = "Restore selected", tint = VaultEmerald)
                            }
                            IconButton(
                                onClick = { showBulkPermanentDeleteConfirm = true },
                                modifier = Modifier.testTag("bulk_purge_button"),
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = "Delete selected forever", tint = VaultCrimson)
                            }
                        } else {
                            IconButton(onClick = onBulkStar, modifier = Modifier.testTag("bulk_star_button")) {
                                Icon(Icons.Rounded.Star, contentDescription = "Toggle star for selected", tint = VaultAmber)
                            }
                            IconButton(
                                onClick = { onBulkArchive(!isArchiveView) },
                                modifier = Modifier.testTag("bulk_archive_button"),
                            ) {
                                Icon(
                                    imageVector = if (isArchiveView) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                    contentDescription = if (isArchiveView) "Unarchive selected" else "Archive selected",
                                    tint = ElectricCyan,
                                )
                            }
                            Box {
                                IconButton(
                                    onClick = { moveCatMenuExpanded = true },
                                    modifier = Modifier.testTag("bulk_move_category_button"),
                                ) {
                                    Icon(Icons.Rounded.DriveFileMove, contentDescription = "Move to category", tint = TextSecondary)
                                }
                                DropdownMenu(
                                    expanded = moveCatMenuExpanded,
                                    onDismissRequest = { moveCatMenuExpanded = false },
                                    containerColor = CyberSlateElevated,
                                ) {
                                    state.categories.forEach { cat ->
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(cat.colorHex)),
                                                )
                                            },
                                            text = { Text(cat.name, color = TextPrimary) },
                                            onClick = {
                                                moveCatMenuExpanded = false
                                                onBulkMoveCategory(cat.id)
                                            },
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = onBulkTrash, modifier = Modifier.testTag("bulk_trash_button")) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Move selected to Trash", tint = VaultCrimson)
                            }
                        }
                    }
                }
            } else if (isSearchOpen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                        .padding(start = 6.dp, end = 12.dp, top = 10.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = {
                            isSearchOpen = false
                            if (searchFieldValue.text.isNotEmpty() || state.searchQuery.isNotEmpty()) {
                                applyProgrammaticSearch("")
                            }
                        },
                        modifier = Modifier.testTag("close_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Close search",
                            tint = TextPrimary,
                        )
                    }
                    OutlinedTextField(
                        value = searchFieldValue,
                        onValueChange = { newValue ->
                            val textChanged = newValue.text != searchFieldValue.text
                            searchFieldValue = newValue
                            if (textChanged) {
                                dispatchSearchText(newValue.text)
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { focusManager.clearFocus() },
                        ),
                        placeholder = {
                            Text(
                                "Search notes, categories…",
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        trailingIcon = {
                            if (searchFieldValue.text.isNotEmpty()) {
                                IconButton(
                                    onClick = { applyProgrammaticSearch("") },
                                    modifier = Modifier.testTag("clear_search_button"),
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = TextSecondary)
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = activeAccent.copy(alpha = 0.14f),
                            unfocusedContainerColor = Color.White.copy(alpha = 0.06f),
                            focusedBorderColor = activeAccent,
                            unfocusedBorderColor = activeAccent.copy(alpha = 0.30f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = activeAccent,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(searchFocusRequester)
                            .testTag("dashboard_search_input"),
                    )
                }

                // Quick smart search filter tokens while search is open
                val quickTokens = listOf(
                    "has:image" to ElectricCyan,
                    "has:reminder" to VaultAmber,
                    "is:locked" to CyberViolet,
                    "is:checklist" to VaultEmerald,
                    "is:starred" to VaultAmber,
                    "is:archived" to CyberViolet,
                    "is:trash" to VaultCrimson,
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(quickTokens) { (tok, accent) ->
                        val active = searchFieldValue.text.lowercase().split(Regex("\\s+")).contains(tok)
                        FilterChip(
                            selected = active,
                            onClick = {
                                val parts = searchFieldValue.text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.toMutableList()
                                if (parts.any { it.equals(tok, ignoreCase = true) }) {
                                    parts.removeAll { it.equals(tok, ignoreCase = true) }
                                } else {
                                    parts.add(tok)
                                }
                                applyProgrammaticSearch(parts.joinToString(" "))
                            },
                            label = {
                                Text(
                                    tok,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = accent.copy(alpha = 0.10f),
                                labelColor = accent,
                                selectedContainerColor = accent,
                                selectedLabelColor = ObsidianVoid,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = active,
                                borderColor = accent.copy(alpha = 0.45f),
                                selectedBorderColor = accent,
                            ),
                        )
                    }
                }
                SearchStatusBar(
                    result = state.searchResult,
                    visibleNoteCount = state.filteredNotes.size,
                    onToggleAllFolders = onToggleSearchAllFolders,
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "CipherVault",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                                maxLines = 1,
                            )
                            SyncStatusPill(
                                status = state.syncStatus,
                                onClick = onSyncPillClick,
                            )
                        }
                        Text(
                            text = "${state.allNotes.size} encrypted · AES-256-GCM",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { isSearchOpen = true },
                            modifier = Modifier.testTag("open_search_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search notes",
                                tint = activeAccent,
                            )
                        }
                        if (state.lanServer.isRunning) {
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("pc_access_status_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Computer,
                                    contentDescription = "PC Web Access active",
                                    tint = VaultEmerald,
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("open_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Security and backup settings",
                                tint = TextSecondary,
                            )
                        }
                        IconButton(
                            onClick = onLockVault,
                            modifier = Modifier.testTag("global_lock_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Lock vault immediately",
                                tint = ElectricCyan,
                            )
                        }
                    }
                }
            }

            // Category & Smart Filter Pills
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item {
                    CategoryFilterPill(
                        label = "All",
                        count = state.allNotes.size,
                        accent = ElectricCyan,
                        selected = state.selectedCategoryId == null,
                        onClick = { onSelectCategory(null) },
                        testTag = "category_pill_all",
                    )
                }
                item {
                    CategoryFilterPill(
                        label = "Starred",
                        count = state.favoritesCount,
                        accent = VaultAmber,
                        selected = state.selectedCategoryId == FilterKeys.FAVORITES,
                        onClick = { onSelectCategory(FilterKeys.FAVORITES) },
                        testTag = "category_pill_favorites",
                        leadingStar = true,
                    )
                }
                item {
                    CategoryFilterPill(
                        label = "Reminders",
                        count = state.remindersCount,
                        accent = VaultAmber,
                        selected = state.selectedCategoryId == FilterKeys.REMINDERS,
                        onClick = { onSelectCategory(FilterKeys.REMINDERS) },
                        testTag = "category_pill_reminders",
                    )
                }
                item {
                    CategoryFilterPill(
                        label = "Images",
                        count = state.attachmentsCount,
                        accent = ElectricCyan,
                        selected = state.selectedCategoryId == FilterKeys.ATTACHMENTS,
                        onClick = { onSelectCategory(FilterKeys.ATTACHMENTS) },
                        testTag = "category_pill_attachments",
                    )
                }
                items(state.categories, key = { it.id }) { category ->
                    CategoryFilterPill(
                        label = category.name,
                        count = state.categoryCounts[category.id] ?: 0,
                        accent = Color(category.colorHex),
                        selected = state.selectedCategoryId == category.id,
                        onClick = { onSelectCategory(category.id) },
                        testTag = "category_pill_${category.id}",
                    )
                }
                item {
                    CategoryFilterPill(
                        label = "Archive",
                        count = state.archivedCount,
                        accent = CyberViolet,
                        selected = state.selectedCategoryId == FilterKeys.ARCHIVE,
                        onClick = { onSelectCategory(FilterKeys.ARCHIVE) },
                        testTag = "category_pill_archive",
                    )
                }
                item {
                    CategoryFilterPill(
                        label = "Trash",
                        count = state.trashedCount,
                        accent = VaultCrimson,
                        selected = state.selectedCategoryId == FilterKeys.TRASH,
                        onClick = { onSelectCategory(FilterKeys.TRASH) },
                        testTag = "category_pill_trash",
                    )
                }
                item {
                    Surface(
                        onClick = onOpenCategoryManager,
                        shape = RoundedCornerShape(50),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, ElectricCyanBorder),
                        modifier = Modifier.testTag("manage_categories_pill"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Manage categories",
                                tint = TextSecondary,
                                modifier = Modifier.size(15.dp),
                            )
                            Text("Manage", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        }
                    }
                }
            }

            // Sort dropdown + Grid/List toggle strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box {
                    Surface(
                        onClick = { sortMenuExpanded = true },
                        shape = RoundedCornerShape(10.dp),
                        color = activeAccent.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.32f)),
                        modifier = Modifier.testTag("sort_dropdown_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = "Sort notes",
                                tint = activeAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Sort: ${state.sortOption.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                        containerColor = CyberSlateElevated,
                    ) {
                        SortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.label,
                                        color = if (option == state.sortOption) ElectricCyan else TextPrimary,
                                        fontWeight = if (option == state.sortOption) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                },
                                onClick = {
                                    onSortChange(option)
                                    sortMenuExpanded = false
                                },
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val lockedCount = state.allNotes.count { it.lockMode != NoteLockMode.NONE }
                    if (lockedCount > 0) {
                        Text(
                            text = "$lockedCount locked",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberViolet,
                            modifier = Modifier.padding(end = 6.dp),
                        )
                    }
                    Box {
                        val viewIcon = when (state.prefs.viewMode) {
                            ViewMode.LIST -> Icons.AutoMirrored.Rounded.ViewList
                            ViewMode.DETAILS -> Icons.Rounded.ViewAgenda
                            ViewMode.GRID -> Icons.Rounded.Apps
                            ViewMode.LARGE_GRID -> Icons.Rounded.GridView
                        }
                        Surface(
                            onClick = { viewMenuExpanded = true },
                            shape = RoundedCornerShape(10.dp),
                            color = activeAccent.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.32f)),
                            modifier = Modifier.testTag("view_mode_toggle"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = viewIcon,
                                    contentDescription = "Change layout view",
                                    tint = activeAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = state.prefs.viewMode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = viewMenuExpanded,
                            onDismissRequest = { viewMenuExpanded = false },
                            containerColor = CyberSlateElevated,
                        ) {
                            ViewMode.entries.forEach { mode ->
                                val modeIcon = when (mode) {
                                    ViewMode.LIST -> Icons.AutoMirrored.Rounded.ViewList
                                    ViewMode.DETAILS -> Icons.Rounded.ViewAgenda
                                    ViewMode.GRID -> Icons.Rounded.Apps
                                    ViewMode.LARGE_GRID -> Icons.Rounded.GridView
                                }
                                val isCurrent = mode == state.prefs.viewMode
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = modeIcon,
                                            contentDescription = null,
                                            tint = if (isCurrent) activeAccent else TextSecondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = mode.label,
                                            color = if (isCurrent) activeAccent else TextPrimary,
                                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                        )
                                    },
                                    onClick = {
                                        onViewModeChange(mode)
                                        viewMenuExpanded = false
                                    },
                                    modifier = Modifier.testTag("view_mode_option_${mode.name.lowercase()}"),
                                )
                            }
                        }
                    }
                }
            }

            // Compact Google auto-backup prompt when signed out
            if (!state.isGoogleSignedIn) {
                Surface(
                    onClick = { if (!state.isGoogleSigningIn) onGoogleSignInClick() },
                    shape = RoundedCornerShape(14.dp),
                    color = ElectricCyan.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, ElectricCyanBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("dashboard_google_backup_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (state.isGoogleSigningIn) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = ElectricCyan,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CloudUpload,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = if (state.isGoogleSigningIn) {
                                "Connecting Google auto-backup…"
                            } else {
                                "Sign in with Google for automatic encrypted backup"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (state.isGoogleSigningIn) "" else "Enable",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricCyan,
                        )
                    }
                }
            }

            // Trash retention banner with Empty Trash action
            if (isTrashView && state.trashedCount > 0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VaultCrimson.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, VaultCrimson.copy(alpha = 0.40f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Notes in Trash auto-delete after 30 days",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = { showEmptyTrashConfirm = true },
                            modifier = Modifier.testTag("empty_trash_button"),
                        ) {
                            Text("Empty Trash", color = VaultCrimson, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Content Area with Responsive Two-Pane Tablet Support
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val availableWidth = maxWidth
                val isTwoPane = availableWidth >= 840.dp
                val highlightedNote = state.filteredNotes.firstOrNull { it.id == selectedDetailNoteId }
                    ?: state.filteredNotes.firstOrNull()

                val handleNoteClick: (NoteSummary) -> Unit = { clicked ->
                    if (isSelectionMode) {
                        onToggleSelectNote(clicked.id)
                    } else if (isTwoPane) {
                        if (selectedDetailNoteId == clicked.id) {
                            onOpenNote(clicked)
                        } else {
                            selectedDetailNoteId = clicked.id
                        }
                    } else {
                        onOpenNote(clicked)
                    }
                }

                if (state.filteredNotes.isEmpty()) {
                    EmptyVaultState(
                        hasAnyNotes = state.allNotes.isNotEmpty() || state.archivedCount > 0 || state.trashedCount > 0,
                        selectedCategoryId = state.selectedCategoryId,
                        activeSearchQuery = state.searchQuery,
                        searchAllFolders = state.searchAllFolders,
                        onClearSearch = { applyProgrammaticSearch("") },
                        onSearchAllFolders = onToggleSearchAllFolders,
                        onCreateNote = onOpenNewNote,
                        onInsertSample = onInsertSampleNote,
                    )
                } else {
                    Row(modifier = Modifier.fillMaxSize()) {
                        val activeSearchMatches = if (state.searchQuery.isNotBlank()) state.searchResult.matches else emptyMap()
                        Box(
                            modifier = Modifier
                                .weight(if (isTwoPane) 0.56f else 1f)
                                .fillMaxHeight(),
                        ) {
                            when (state.prefs.viewMode) {
                                ViewMode.LIST -> {
                                    LazyColumn(
                                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 156.dp + navBottomPadding),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxSize(),
                                    ) {
                                        items(state.filteredNotes, key = { it.id }) { note ->
                                            NoteCompactListRow(
                                                note = note,
                                                category = catLookup[note.categoryId],
                                                searchMatch = activeSearchMatches[note.id],
                                                isSelected = note.id in state.selectedNoteIds || (isTwoPane && highlightedNote?.id == note.id),
                                                onClick = { handleNoteClick(note) },
                                                onLongClick = { onToggleSelectNote(note.id) },
                                                onToggleFavorite = { onToggleFavorite(note.id) },
                                            )
                                        }
                                    }
                                }

                                ViewMode.DETAILS -> {
                                    LazyColumn(
                                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 156.dp + navBottomPadding),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.fillMaxSize(),
                                    ) {
                                        items(state.filteredNotes, key = { it.id }) { note ->
                                            NoteVaultCard(
                                                note = note,
                                                category = catLookup[note.categoryId],
                                                viewMode = ViewMode.DETAILS,
                                                searchMatch = activeSearchMatches[note.id],
                                                isSelected = note.id in state.selectedNoteIds || (isTwoPane && highlightedNote?.id == note.id),
                                                onClick = { handleNoteClick(note) },
                                                onLongClick = { onToggleSelectNote(note.id) },
                                                onToggleFavorite = { onToggleFavorite(note.id) },
                                                onRestore = { onRestoreNote(note.id) },
                                                onPermanentDelete = { onPermanentDeleteNote(note.id) },
                                            )
                                        }
                                    }
                                }

                                ViewMode.GRID -> {
                                    val compactColumns = if (!isTwoPane && availableWidth >= 600.dp) 4 else 3
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(compactColumns),
                                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 156.dp + navBottomPadding),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxSize(),
                                    ) {
                                        items(state.filteredNotes, key = { it.id }) { note ->
                                            NoteSmallGridBoxCard(
                                                note = note,
                                                category = catLookup[note.categoryId],
                                                compact = true,
                                                searchMatch = activeSearchMatches[note.id],
                                                isSelected = note.id in state.selectedNoteIds || (isTwoPane && highlightedNote?.id == note.id),
                                                onClick = { handleNoteClick(note) },
                                                onLongClick = { onToggleSelectNote(note.id) },
                                                onToggleFavorite = { onToggleFavorite(note.id) },
                                            )
                                        }
                                    }
                                }

                                ViewMode.LARGE_GRID -> {
                                    val largeColumns = if (!isTwoPane && availableWidth >= 600.dp) 3 else 2
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(largeColumns),
                                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 156.dp + navBottomPadding),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxSize(),
                                    ) {
                                        items(state.filteredNotes, key = { it.id }) { note ->
                                            NoteSmallGridBoxCard(
                                                note = note,
                                                category = catLookup[note.categoryId],
                                                compact = false,
                                                searchMatch = activeSearchMatches[note.id],
                                                isSelected = note.id in state.selectedNoteIds || (isTwoPane && highlightedNote?.id == note.id),
                                                onClick = { handleNoteClick(note) },
                                                onLongClick = { onToggleSelectNote(note.id) },
                                                onToggleFavorite = { onToggleFavorite(note.id) },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (isTwoPane && highlightedNote != null) {
                            TabletNoteInspectorPane(
                                note = highlightedNote,
                                category = catLookup[highlightedNote.categoryId],
                                onOpenEditor = { onOpenNote(highlightedNote) },
                                onToggleFavorite = { onToggleFavorite(highlightedNote.id) },
                                onArchiveToggle = { onArchiveNote(highlightedNote.id, !highlightedNote.isArchived) },
                                onRestore = { onRestoreNote(highlightedNote.id) },
                                onPermanentDelete = { onPermanentDeleteNote(highlightedNote.id) },
                                modifier = Modifier
                                    .weight(0.44f)
                                    .fillMaxHeight()
                                    .padding(top = 6.dp, end = 16.dp, bottom = 20.dp + navBottomPadding),
                            )
                        }
                    }
                }
            }
            }
        }
    }

    if (showEmptyTrashConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyTrashConfirm = false },
            containerColor = CyberSlateElevated,
            title = { Text("Empty Trash?", color = VaultCrimson) },
            text = {
                Text(
                    "Permanently delete all ${state.trashedCount} trashed note(s)? This cannot be undone.",
                    color = TextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEmptyTrashConfirm = false
                        onEmptyTrash()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VaultCrimson, contentColor = TextPrimary),
                    modifier = Modifier.testTag("confirm_empty_trash_button"),
                ) {
                    Text("Delete All Forever")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyTrashConfirm = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
        )
    }

    if (showBulkPermanentDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBulkPermanentDeleteConfirm = false },
            containerColor = CyberSlateElevated,
            title = { Text("Delete Selected Forever?", color = VaultCrimson) },
            text = {
                Text(
                    "Permanently delete ${state.selectedNoteIds.size} selected note(s)? This cannot be undone.",
                    color = TextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBulkPermanentDeleteConfirm = false
                        onBulkPermanentDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VaultCrimson, contentColor = TextPrimary),
                ) {
                    Text("Delete Forever")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkPermanentDeleteConfirm = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun CategoryFilterPill(
    label: String,
    count: Int,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    leadingStar: Boolean = false,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (leadingStar) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (selected) ObsidianVoid else accent,
                        modifier = Modifier.size(14.dp),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (selected) ObsidianVoid.copy(alpha = 0.85f) else accent),
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) ObsidianVoid.copy(alpha = 0.78f) else TextMuted,
                )
            }
        },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = accent.copy(alpha = 0.14f),
            labelColor = TextPrimary,
            selectedContainerColor = accent,
            selectedLabelColor = ObsidianVoid,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = accent.copy(alpha = 0.45f),
            selectedBorderColor = accent,
        ),
        modifier = Modifier.testTag(testTag),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteCompactListRow(
    note: NoteSummary,
    category: CategoryItem?,
    searchMatch: SearchMatchInfo? = null,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onToggleFavorite: () -> Unit,
) {
    val isLocked = note.lockMode != NoteLockMode.NONE
    val catColor = Color(category?.colorHex ?: 0xFF06B6D4L)
    val matchTerms = searchMatch?.terms.orEmpty()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlassCard(
                accentColor = catColor,
                cornerRadius = 14,
                isLocked = isLocked,
            )
            .then(
                if (isSelected) Modifier.border(1.5.dp, ElectricCyan, RoundedCornerShape(14.dp))
                else Modifier,
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
            .testTag("note_card_${note.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Selected",
                tint = ElectricCyan,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (isLocked) CyberViolet else catColor),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = buildHighlightedText(note.title, matchTerms),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isLocked) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Note locked",
                        tint = CyberViolet,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
            if (!isLocked && !searchMatch?.snippet.isNullOrBlank()) {
                Text(
                    text = buildHighlightedText(searchMatch.snippet.orEmpty(), matchTerms),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = category?.name ?: "General",
                    style = MaterialTheme.typography.labelSmall,
                    color = catColor,
                    maxLines = 1,
                )
                Text(
                    text = "· ${FormatRelativeTime(note.updatedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1,
                )
                if (note.checklistTotal > 0 && !isLocked) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckBox,
                            contentDescription = "Checklist progress",
                            tint = VaultEmerald,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "${note.checklistDone}/${note.checklistTotal}",
                            style = MaterialTheme.typography.labelSmall,
                            color = VaultEmerald,
                        )
                    }
                }
                if (note.imageCount > 0 && !isLocked) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = "Image attachments",
                            tint = ElectricCyan,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "${note.imageCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                        )
                    }
                }
                if (note.reminder != null && note.reminder.enabled && !isLocked) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = "Reminder scheduled",
                        tint = VaultAmber,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onToggleFavorite)
                .testTag("note_star_${note.id}"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (note.isPinned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                contentDescription = if (note.isPinned) "Remove from favorites" else "Add to favorites",
                tint = if (note.isPinned) VaultAmber else TextMuted.copy(alpha = 0.72f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteSmallGridBoxCard(
    note: NoteSummary,
    category: CategoryItem?,
    compact: Boolean = false,
    searchMatch: SearchMatchInfo? = null,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onToggleFavorite: () -> Unit,
) {
    val isLocked = note.lockMode != NoteLockMode.NONE
    val catColor = Color(category?.colorHex ?: 0xFF06B6D4L)
    val topBarTextColor = if (catColor.luminance() > 0.36f) ObsidianVoid else Color.White
    val cornerRadius = if (compact) 12 else 14
    val matchTerms = searchMatch?.terms.orEmpty()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(if (compact) 0.92f else 0.95f)
            .frostedGlassCard(
                accentColor = catColor,
                cornerRadius = cornerRadius,
                isLocked = isLocked,
            )
            .then(
                if (isSelected) Modifier.border(1.5.dp, ElectricCyan, RoundedCornerShape(cornerRadius.dp))
                else Modifier,
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("note_card_${note.id}"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Category color header band across the top edge of the box
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(catColor, catColor.copy(alpha = 0.80f)),
                        ),
                    )
                    .padding(
                        horizontal = if (compact) 6.dp else 8.dp,
                        vertical = if (compact) 3.dp else 5.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = category?.name ?: "General",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compact) 9.sp else 10.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = topBarTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = topBarTextColor,
                        modifier = Modifier.size(if (compact) 10.dp else 12.dp),
                    )
                } else if (isLocked) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Note locked",
                        tint = topBarTextColor,
                        modifier = Modifier.size(if (compact) 10.dp else 11.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (compact) 7.dp else 9.dp,
                        vertical = if (compact) 5.dp else 7.dp,
                    ),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 3.dp)) {
                    Text(
                        text = buildHighlightedText(note.title, matchTerms),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = if (compact) 11.sp else 12.5.sp,
                            lineHeight = if (compact) 13.5.sp else 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isLocked) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = CyberViolet,
                                modifier = Modifier.size(if (compact) 9.5.dp else 11.dp),
                            )
                            Text(
                                text = if (note.lockMode == NoteLockMode.CUSTOM_PIN) "PIN locked" else "Key locked",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (compact) 9.sp else 10.sp,
                                ),
                                color = CyberViolet,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        val displaySnippet = searchMatch?.snippet?.takeIf { it.isNotBlank() } ?: note.preview
                        if (displaySnippet.isNotBlank()) {
                            Text(
                                text = buildHighlightedText(displaySnippet, matchTerms),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = if (compact) 9.5.sp else 10.5.sp,
                                    lineHeight = if (compact) 12.sp else 13.5.sp,
                                ),
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Bottom micro-metadata (leaves right space for 48dp star target)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = if (compact) 18.dp else 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp),
                ) {
                    if (note.trashedAt > 0L) {
                        val daysLeft = (((note.trashedAt + FilterKeys.TRASH_RETENTION_MS) - System.currentTimeMillis()) / (24L * 60L * 60L * 1000L))
                            .coerceIn(0L, FilterKeys.TRASH_RETENTION_DAYS.toLong())
                        Text(
                            text = "${daysLeft}d left",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 8.5.sp else 9.5.sp),
                            color = VaultCrimson,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    } else {
                        Text(
                            text = FormatRelativeTime(note.updatedAt),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 8.5.sp else 9.5.sp),
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    val microIconSize = if (compact) 9.5.dp else 11.dp
                    if (note.checklistTotal > 0 && !isLocked) {
                        Icon(
                            imageVector = Icons.Rounded.CheckBox,
                            contentDescription = "Checklist",
                            tint = VaultEmerald,
                            modifier = Modifier.size(microIconSize),
                        )
                    }
                    if (note.imageCount > 0 && !isLocked) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = "Images attached",
                            tint = ElectricCyan,
                            modifier = Modifier.size(microIconSize),
                        )
                    }
                    if (note.reminder != null && note.reminder.enabled && !isLocked) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "Reminder scheduled",
                            tint = VaultAmber,
                            modifier = Modifier.size(microIconSize),
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onToggleFavorite)
                .padding(
                    end = if (compact) 6.dp else 8.dp,
                    bottom = if (compact) 4.dp else 6.dp,
                )
                .testTag("note_star_${note.id}"),
            contentAlignment = Alignment.BottomEnd,
        ) {
            Icon(
                imageVector = if (note.isPinned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                contentDescription = if (note.isPinned) "Remove from favorites" else "Add to favorites",
                tint = if (note.isPinned) VaultAmber else TextMuted.copy(alpha = 0.72f),
                modifier = Modifier.size(if (compact) 13.dp else 15.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteVaultCard(
    note: NoteSummary,
    category: CategoryItem?,
    viewMode: ViewMode,
    searchMatch: SearchMatchInfo? = null,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onToggleFavorite: () -> Unit,
    onRestore: () -> Unit = {},
    onPermanentDelete: () -> Unit = {},
) {
    val isLocked = note.lockMode != NoteLockMode.NONE
    val catColor = Color(category?.colorHex ?: 0xFF06B6D4L)
    val matchTerms = searchMatch?.terms.orEmpty()
    val isLarge = viewMode == ViewMode.LARGE_GRID
    val isDetails = viewMode == ViewMode.DETAILS
    val cornerRad = if (isLarge) 22 else 18
    val maxPreviewLines = when (viewMode) {
        ViewMode.LIST -> 1
        ViewMode.DETAILS -> 4
        ViewMode.GRID -> 3
        ViewMode.LARGE_GRID -> 6
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlassCard(
                accentColor = catColor,
                cornerRadius = cornerRad,
                isLocked = isLocked,
            )
            .then(
                if (isSelected) Modifier.border(1.5.dp, ElectricCyan, RoundedCornerShape(cornerRad.dp))
                else Modifier,
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(
                start = if (isLarge) 16.dp else 12.dp,
                end = if (isLarge) 16.dp else 12.dp,
                top = if (isLarge) 8.dp else 4.dp,
                bottom = if (isLarge) 16.dp else 12.dp,
            )
            .testTag("note_card_${note.id}"),
        verticalArrangement = Arrangement.spacedBy(if (isLarge) 10.dp else 6.dp),
    ) {
        // Header row: Category color label pill + star favorite & lock indicators
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(50))
                    .background(catColor.copy(alpha = 0.16f))
                    .border(0.8.dp, catColor.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(catColor),
                )
                Text(
                    text = category?.name ?: "General",
                    style = MaterialTheme.typography.labelSmall,
                    color = catColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isLocked) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(CyberViolet.copy(alpha = 0.2f))
                            .border(0.8.dp, CyberViolet.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Note locked",
                            tint = CyberViolet,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onToggleFavorite)
                        .testTag("note_star_${note.id}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (note.isPinned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = if (note.isPinned) "Remove from favorites" else "Add to favorites",
                        tint = if (note.isPinned) VaultAmber else TextMuted.copy(alpha = 0.72f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Title
        Text(
            text = buildHighlightedText(note.title, matchTerms),
            style = if (isLarge) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        // Masked hash placeholder or preview (uses full-body match snippet when searching)
        if (isLocked) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A0F1D).copy(alpha = 0.85f))
                    .border(1.dp, CyberViolet.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = if (isLarge) 14.dp else 9.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = CyberViolet,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = if (note.lockMode == NoteLockMode.CUSTOM_PIN) "PIN ENCRYPTED" else "MASTER LOCKED",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberViolet,
                    )
                }
                Text(
                    text = note.preview,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.alpha(0.75f),
                )
            }
        } else {
            val previewText = searchMatch?.snippet?.takeIf { it.isNotBlank() }
                ?: note.preview.ifEmpty { "Empty encrypted note" }
            Text(
                text = buildHighlightedText(previewText, matchTerms),
                style = if (isLarge) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = maxPreviewLines,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Slim checklist progress bar on larger card views
        if ((isDetails || isLarge) && note.checklistTotal > 0 && !isLocked) {
            val pct = note.checklistDone.toFloat() / note.checklistTotal.toFloat()
            LinearProgressIndicator(
                progress = { pct },
                color = if (note.checklistDone == note.checklistTotal) VaultEmerald else catColor,
                trackColor = Color.White.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
            )
        }

        // Footer metadata
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = FormatRelativeTime(note.updatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
                if ((isDetails || isLarge) && !isLocked) {
                    Text(
                        text = "· ${note.wordCount} words · ${note.charCount} ch",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (note.reminder != null && note.reminder.enabled && !isLocked) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "Reminder active",
                            tint = VaultAmber,
                            modifier = Modifier.size(12.dp),
                        )
                        if (isDetails || isLarge) {
                            Text(
                                text = formatReminderBadge(note.reminder),
                                style = MaterialTheme.typography.labelSmall,
                                color = VaultAmber,
                            )
                        }
                    }
                }
                if (note.imageCount > 0 && !isLocked) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = "Attached images",
                            tint = ElectricCyan,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "${note.imageCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                        )
                    }
                }
                if (note.checklistTotal > 0 && !isLocked) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckBox,
                            contentDescription = "Checklist progress",
                            tint = VaultEmerald,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "${note.checklistDone}/${note.checklistTotal}",
                            style = MaterialTheme.typography.labelSmall,
                            color = VaultEmerald,
                        )
                    }
                } else if (note.imageCount == 0 && (note.reminder == null || !note.reminder.enabled)) {
                    Text(
                        text = "IV:${note.ivPreview.take(5)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = catColor.copy(alpha = 0.85f),
                    )
                }
            }
        }
        if (note.trashedAt > 0L) {
            val daysLeft = (((note.trashedAt + FilterKeys.TRASH_RETENTION_MS) - System.currentTimeMillis()) / (24L * 60L * 60L * 1000L))
                .coerceIn(0L, FilterKeys.TRASH_RETENTION_DAYS.toLong())
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${daysLeft}d left",
                    style = MaterialTheme.typography.labelSmall,
                    color = VaultCrimson,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = onRestore) {
                        Text("Restore", color = VaultEmerald, style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(onClick = onPermanentDelete) {
                        Text("Delete", color = VaultCrimson, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletNoteInspectorPane(
    note: NoteSummary,
    category: CategoryItem?,
    onOpenEditor: () -> Unit,
    onToggleFavorite: () -> Unit,
    onArchiveToggle: () -> Unit,
    onRestore: () -> Unit,
    onPermanentDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLocked = note.lockMode != NoteLockMode.NONE
    val catColor = Color(category?.colorHex ?: 0xFF06B6D4L)

    Column(
        modifier = modifier
            .frostedGlassCard(accentColor = catColor, cornerRadius = 22, isLocked = isLocked)
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = category?.name ?: "General",
                style = MaterialTheme.typography.labelLarge,
                color = catColor,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (note.isPinned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Toggle favorite",
                        tint = if (note.isPinned) VaultAmber else TextMuted,
                    )
                }
                if (note.trashedAt == 0L) {
                    IconButton(onClick = onArchiveToggle) {
                        Icon(
                            imageVector = if (note.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                            contentDescription = if (note.isArchived) "Unarchive" else "Archive",
                            tint = TextSecondary,
                        )
                    }
                }
            }
        }

        Text(
            text = note.title,
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
        )

        Text(
            text = "Updated ${FormatRelativeTime(note.updatedAt)} · IV:${note.ivPreview.take(6)}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = TextMuted,
        )

        HorizontalDivider(color = HairlineDivider)

        if (isLocked) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard(14, CyberViolet.copy(alpha = 0.45f), Color(0xFF0A0F1D))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = CyberViolet)
                    Text(
                        text = if (note.lockMode == NoteLockMode.CUSTOM_PIN) "Dedicated PIN Encrypted" else "Master Key Protected",
                        style = MaterialTheme.typography.titleSmall,
                        color = CyberViolet,
                    )
                }
                Text(
                    text = "Contents remain sealed until unlocked with your password or PIN.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        } else {
            Text(
                text = note.preview.ifEmpty { "Empty encrypted note" },
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary,
            )
            if (note.checklistTotal > 0) {
                Text(
                    text = "Checklist progress: ${note.checklistDone}/${note.checklistTotal} completed",
                    style = MaterialTheme.typography.labelMedium,
                    color = VaultEmerald,
                )
            }
            if (note.imageCount > 0) {
                Text(
                    text = "${note.imageCount} encrypted image attachment(s)",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan,
                )
            }
            if (note.reminder != null && note.reminder.enabled) {
                Text(
                    text = "Reminder: ${formatReminderBadge(note.reminder)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = VaultAmber,
                )
            }
        }

        Spacer(Modifier.weight(1f))

        if (note.trashedAt > 0L) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onRestore,
                    colors = ButtonDefaults.buttonColors(containerColor = VaultEmerald, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Restore")
                }
                OutlinedButton(
                    onClick = onPermanentDelete,
                    border = BorderStroke(1.dp, VaultCrimson),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Delete Forever", color = VaultCrimson)
                }
            }
        } else {
            Button(
                onClick = onOpenEditor,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isLocked) CyberViolet else catColor,
                    contentColor = ObsidianVoid,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(
                    imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(if (isLocked) "Unlock & Edit" else "Open in Editor", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun EmptyVaultState(
    hasAnyNotes: Boolean,
    selectedCategoryId: String?,
    activeSearchQuery: String = "",
    searchAllFolders: Boolean = false,
    onClearSearch: () -> Unit = {},
    onSearchAllFolders: () -> Unit = {},
    onCreateNote: () -> Unit,
    onInsertSample: () -> Unit,
) {
    val isSearching = activeSearchQuery.isNotBlank()
    val isFavorites = selectedCategoryId == FilterKeys.FAVORITES
    val iconColor = when {
        isSearching -> ElectricCyan
        selectedCategoryId == FilterKeys.FAVORITES || selectedCategoryId == FilterKeys.REMINDERS -> VaultAmber
        selectedCategoryId == FilterKeys.ARCHIVE -> CyberViolet
        selectedCategoryId == FilterKeys.TRASH -> VaultCrimson
        else -> ElectricCyan
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(iconColor.copy(alpha = 0.14f))
                .border(1.dp, iconColor.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = when {
                    isSearching -> Icons.Rounded.Search
                    selectedCategoryId == FilterKeys.FAVORITES -> Icons.Rounded.Star
                    selectedCategoryId == FilterKeys.REMINDERS -> Icons.Rounded.NotificationsActive
                    selectedCategoryId == FilterKeys.ATTACHMENTS -> Icons.Rounded.Image
                    selectedCategoryId == FilterKeys.ARCHIVE -> Icons.Rounded.Archive
                    selectedCategoryId == FilterKeys.TRASH -> Icons.Rounded.DeleteOutline
                    else -> Icons.Rounded.Shield
                },
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = when {
                isSearching -> "No Matching Notes"
                selectedCategoryId == FilterKeys.TRASH -> "Trash Is Empty"
                selectedCategoryId == FilterKeys.ARCHIVE -> "No Archived Notes"
                selectedCategoryId == FilterKeys.REMINDERS -> "No Active Reminders"
                selectedCategoryId == FilterKeys.ATTACHMENTS -> "No Image Attachments"
                isFavorites -> "No Starred Notes Yet"
                hasAnyNotes -> "No Matching Notes"
                else -> "Your Vault Is Ready"
            },
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = when {
                isSearching && !searchAllFolders -> "No unlocked note matched \"$activeSearchQuery\" in this folder. Locked note bodies are never scanned."
                isSearching -> "No unlocked note matched \"$activeSearchQuery\" across your vault. Locked note bodies are never scanned."
                selectedCategoryId == FilterKeys.TRASH -> "Deleted notes stay here for 30 days before automatic erasure."
                selectedCategoryId == FilterKeys.ARCHIVE -> "Archive finished notes to keep your active vault focused."
                isFavorites -> "Tap the star icon on any note card or inside the editor to keep your favorites here."
                hasAnyNotes -> "Try clearing your search query or switching category filters."
                else -> "Create your first AES-256-GCM encrypted note, checklist, or credential entry."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
        if (isSearching) {
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!searchAllFolders && hasAnyNotes) {
                    Button(
                        onClick = onSearchAllFolders,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("empty_search_all_folders_button"),
                    ) {
                        Text("Search All Folders")
                    }
                }
                OutlinedButton(
                    onClick = onClearSearch,
                    border = BorderStroke(1.dp, ElectricCyanBorderStrong),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("empty_clear_search_button"),
                ) {
                    Text("Clear Search", color = ElectricCyan)
                }
            }
        } else if (!hasAnyNotes && selectedCategoryId == null) {
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onCreateNote,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("empty_create_note_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Create Encrypted Note")
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onInsertSample,
                border = BorderStroke(1.dp, ElectricCyanBorderStrong),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("insert_guide_note_button"),
            ) {
                Text("Insert Welcome Security Guide", color = ElectricCyan)
            }
        }
    }
}
