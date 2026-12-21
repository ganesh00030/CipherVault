package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VaultEmerald

data class ChecklistItemState(
    val id: Long,
    val text: String,
    val checked: Boolean,
)

data class ParsedChecklistContent(
    val extraLines: List<String>,
    val items: List<ChecklistItemState>,
)

private val CHECKLIST_LINE_REGEX = Regex("^\\s*- \\[([ xX])] (.*)$")

fun isChecklistDominantBody(body: String): Boolean {
    val nonBlank = body.lines().filter { it.isNotBlank() }
    if (nonBlank.isEmpty()) return false
    val checklistCount = nonBlank.count { CHECKLIST_LINE_REGEX.matches(it) }
    return checklistCount > 0 && checklistCount * 2 >= nonBlank.size
}

fun parseChecklistFromBody(body: String, nextId: () -> Long): ParsedChecklistContent {
    val extra = mutableListOf<String>()
    val items = mutableListOf<ChecklistItemState>()
    for (line in body.lines()) {
        val match = CHECKLIST_LINE_REGEX.matchEntire(line)
        if (match != null) {
            val checked = match.groupValues[1].equals("x", ignoreCase = true)
            val text = match.groupValues[2]
            items += ChecklistItemState(id = nextId(), text = text, checked = checked)
        } else if (line.isNotBlank()) {
            extra += line
        }
    }
    return ParsedChecklistContent(extraLines = extra, items = items)
}

fun serializeChecklistToBody(extraLines: List<String>, items: List<ChecklistItemState>): String {
    val checklistLines = items.map { item ->
        val marker = if (item.checked) "[x]" else "[ ]"
        "- $marker ${item.text}"
    }
    return buildList {
        if (extraLines.isNotEmpty()) {
            addAll(extraLines)
            if (checklistLines.isNotEmpty()) add("")
        }
        addAll(checklistLines)
    }.joinToString("\n")
}

@Composable
fun ChecklistEditorSection(
    items: List<ChecklistItemState>,
    extraLines: List<String>,
    accentColor: Color,
    onToggleItem: (Long) -> Unit,
    onUpdateItemText: (Long, String) -> Unit,
    onRemoveItem: (Long) -> Unit,
    onAddItem: (String) -> Unit,
    onClearCompleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var draftText by remember { mutableStateOf("") }
    val doneCount = items.count { it.checked }
    val totalCount = items.size
    val progress = if (totalCount > 0) doneCount.toFloat() / totalCount.toFloat() else 0f

    val submitDraft: () -> Unit = {
        val trimmed = draftText.trim()
        if (trimmed.isNotEmpty()) {
            onAddItem(trimmed)
            draftText = ""
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .frostedGlassCard(accentColor = accentColor, cornerRadius = 18)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header + completion progress
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckBox,
                    contentDescription = null,
                    tint = if (totalCount > 0 && doneCount == totalCount) VaultEmerald else accentColor,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (totalCount == 0) "Checklist" else "$doneCount of $totalCount done",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                )
            }
            if (doneCount > 0) {
                TextButton(
                    onClick = onClearCompleted,
                    modifier = Modifier.testTag("checklist_clear_completed"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Clear done", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }

        if (totalCount > 0) {
            LinearProgressIndicator(
                progress = { progress },
                color = if (doneCount == totalCount) VaultEmerald else accentColor,
                trackColor = Color.White.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
            )
        }

        // Preserve any non-checklist intro text cleanly
        if (extraLines.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Text(
                    text = extraLines.joinToString("\n"),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        // Active checklist item rows
        if (items.isEmpty()) {
            Text(
                text = "Add your first task below. Everything is AES-256-GCM encrypted when saved.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { item ->
                    key(item.id) {
                        val rowBg by animateColorAsState(
                            targetValue = if (item.checked) {
                                Color.White.copy(alpha = 0.03f)
                            } else {
                                accentColor.copy(alpha = 0.10f)
                            },
                            label = "checklist_row_bg",
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(rowBg)
                                .border(
                                    width = 1.dp,
                                    color = if (item.checked) Color.White.copy(alpha = 0.08f) else accentColor.copy(alpha = 0.28f),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .padding(end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = { onToggleItem(item.id) },
                                modifier = Modifier.testTag("checklist_toggle_${item.id}"),
                            ) {
                                Icon(
                                    imageVector = if (item.checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                    contentDescription = if (item.checked) "Mark incomplete" else "Mark complete",
                                    tint = if (item.checked) VaultEmerald else accentColor,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            BasicTextField(
                                value = item.text,
                                onValueChange = { onUpdateItemText(item.id, it.replace("\n", " ")) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = if (item.checked) TextMuted else TextPrimary,
                                    textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                                ),
                                cursorBrush = SolidColor(accentColor),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 12.dp),
                            )
                            IconButton(
                                onClick = { onRemoveItem(item.id) },
                                modifier = Modifier.testTag("checklist_remove_${item.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove checklist item",
                                    tint = TextMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Add new item input row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.07f))
                .border(1.dp, accentColor.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp),
            )
            Box(modifier = Modifier.weight(1f)) {
                if (draftText.isEmpty()) {
                    Text(
                        text = "Add checklist item…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                    )
                }
                BasicTextField(
                    value = draftText,
                    onValueChange = { draftText = it.replace("\n", "") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                    cursorBrush = SolidColor(accentColor),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitDraft() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                        .testTag("checklist_new_item_input"),
                )
            }
            Surface(
                onClick = submitDraft,
                enabled = draftText.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                color = if (draftText.isNotBlank()) accentColor else Color.White.copy(alpha = 0.08f),
                border = if (draftText.isNotBlank()) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier.testTag("checklist_add_item_button"),
            ) {
                Text(
                    text = "Add",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (draftText.isNotBlank()) ObsidianVoid else TextMuted,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
fun rememberChecklistIdCounter(initial: Long = 1L): () -> Long {
    val counter = remember { mutableLongStateOf(initial) }
    return {
        val id = counter.longValue
        counter.longValue = id + 1L
        id
    }
}
