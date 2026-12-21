package com.example.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.NoteReminderConfig
import com.example.data.model.ReminderRecurrence
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VaultAmber
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ReminderPickerSection(
    reminder: NoteReminderConfig?,
    accentColor: Color,
    onReminderChange: (NoteReminderConfig?) -> Unit,
    onEnsureNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val dateFormatter = remember { SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()) }
    val timeFormatter = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    val openDatePicker: (NoteReminderConfig) -> Unit = { current ->
        val cal = Calendar.getInstance().apply { timeInMillis = current.triggerAtMillis }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val updated = Calendar.getInstance().apply {
                    timeInMillis = current.triggerAtMillis
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }
                onReminderChange(current.copy(triggerAtMillis = updated.timeInMillis, enabled = true))
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH),
        ).show()
    }

    val openTimePicker: (NoteReminderConfig) -> Unit = { current ->
        val cal = Calendar.getInstance().apply { timeInMillis = current.triggerAtMillis }
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                val updated = Calendar.getInstance().apply {
                    timeInMillis = current.triggerAtMillis
                    set(Calendar.HOUR_OF_DAY, hourOfDay)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                onReminderChange(current.copy(triggerAtMillis = updated.timeInMillis, enabled = true))
            },
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            false,
        ).show()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .frostedGlassCard(
                accentColor = if (reminder != null && reminder.enabled) VaultAmber else accentColor,
                cornerRadius = 16,
            )
            .padding(12.dp),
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
            ) {
                Icon(
                    imageVector = if (reminder != null && reminder.enabled) {
                        Icons.Rounded.NotificationsActive
                    } else {
                        Icons.Rounded.NotificationsNone
                    },
                    contentDescription = null,
                    tint = if (reminder != null && reminder.enabled) VaultAmber else accentColor,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (reminder != null && reminder.enabled) "Reminder Active" else "Recurring Reminder",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                )
            }

            if (reminder == null) {
                Surface(
                    onClick = {
                        onEnsureNotificationPermission()
                        val defaultCal = Calendar.getInstance().apply {
                            add(Calendar.HOUR_OF_DAY, 1)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        onReminderChange(
                            NoteReminderConfig(
                                triggerAtMillis = defaultCal.timeInMillis,
                                recurrence = ReminderRecurrence.NONE,
                                enabled = true,
                            ),
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = VaultAmber.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, VaultAmber.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("editor_add_reminder_button"),
                ) {
                    Text(
                        text = "Set Reminder",
                        style = MaterialTheme.typography.labelMedium,
                        color = VaultAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            } else {
                IconButton(
                    onClick = { onReminderChange(null) },
                    modifier = Modifier.testTag("editor_remove_reminder_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove reminder",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        if (reminder == null) {
            Text(
                text = "Schedule a one-time or recurring reminder (daily, weekly, monthly, yearly) with privacy-safe notifications.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
            )
        } else {
            // Date & time buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = { openDatePicker(reminder) },
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.07f),
                    border = BorderStroke(1.dp, VaultAmber.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("reminder_date_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = VaultAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = dateFormatter.format(Date(reminder.triggerAtMillis)),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            maxLines = 1,
                        )
                    }
                }
                Surface(
                    onClick = { openTimePicker(reminder) },
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.07f),
                    border = BorderStroke(1.dp, VaultAmber.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reminder_time_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = VaultAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = timeFormatter.format(Date(reminder.triggerAtMillis)),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Recurrence selector strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Repeat,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier
                        .size(16.dp)
                        .padding(end = 2.dp),
                )
                ReminderRecurrence.entries.forEach { rec ->
                    val selected = reminder.recurrence == rec
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onEnsureNotificationPermission()
                            onReminderChange(reminder.copy(recurrence = rec, enabled = true))
                        },
                        label = {
                            Text(rec.label, style = MaterialTheme.typography.labelMedium)
                        },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.06f),
                            labelColor = TextSecondary,
                            selectedContainerColor = VaultAmber,
                            selectedLabelColor = ObsidianVoid,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = VaultAmber.copy(alpha = 0.30f),
                            selectedBorderColor = VaultAmber,
                        ),
                        modifier = Modifier.testTag("reminder_recurrence_${rec.name.lowercase()}"),
                    )
                }
            }
        }
    }
}

fun formatReminderBadge(reminder: NoteReminderConfig): String {
    return if (reminder.recurrence != ReminderRecurrence.NONE) {
        reminder.recurrence.shortLabel
    } else {
        SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(reminder.triggerAtMillis))
    }
}
