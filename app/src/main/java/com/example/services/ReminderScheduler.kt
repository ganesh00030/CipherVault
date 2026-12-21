package com.example.services

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.model.NoteReminderConfig
import com.example.data.model.ReminderRecurrence
import org.json.JSONObject

/**
 * Schedules and persists local recurring note reminders using AlarmManager
 * (no restricted SCHEDULE_EXACT_ALARM permission required).
 * Notifications use privacy-safe public wording to protect zero-knowledge content.
 */
object ReminderScheduler {
    const val CHANNEL_ID = "ciphervault_reminders"
    const val EXTRA_NOTE_ID = "extra_note_id"
    const val EXTRA_LABEL = "extra_label"
    const val EXTRA_RECURRENCE = "extra_recurrence"
    const val EXTRA_TRIGGER_AT = "extra_trigger_at"

    private const val PREFS_NAME = "ciphervault_reminders_store"
    private const val KEY_SCHEDULES = "schedules_json"

    data class StoredSchedule(
        val noteId: String,
        val label: String,
        val triggerAtMillis: Long,
        val recurrence: ReminderRecurrence,
        val enabled: Boolean,
    )

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Vault Reminders",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Scheduled and recurring reminders for your CipherVault notes"
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun scheduleForNote(
        context: Context,
        noteId: String,
        label: String,
        reminder: NoteReminderConfig?,
    ) {
        val appContext = context.applicationContext
        if (reminder == null || !reminder.enabled) {
            cancelForNote(appContext, noteId)
            return
        }
        val nextAt = reminder.nextTriggerAfter(System.currentTimeMillis())
        if (nextAt == null) {
            cancelForNote(appContext, noteId)
            return
        }

        ensureNotificationChannel(appContext)
        val safeLabel = label.trim().ifEmpty { "Encrypted note" }.take(60)
        saveSchedule(
            appContext,
            StoredSchedule(
                noteId = noteId,
                label = safeLabel,
                triggerAtMillis = nextAt,
                recurrence = reminder.recurrence,
                enabled = true,
            ),
        )
        setAlarm(appContext, noteId, safeLabel, nextAt, reminder.recurrence)
    }

    fun cancelForNote(context: Context, noteId: String) {
        val appContext = context.applicationContext
        removeSchedule(appContext, noteId)
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pending = buildPendingIntent(appContext, noteId, "", 0L, ReminderRecurrence.NONE)
        alarmManager.cancel(pending)
        pending.cancel()
    }

    fun rescheduleAll(context: Context) {
        val appContext = context.applicationContext
        val now = System.currentTimeMillis()
        val schedules = loadSchedules(appContext)
        schedules.forEach { schedule ->
            if (!schedule.enabled) return@forEach
            val config = NoteReminderConfig(
                triggerAtMillis = schedule.triggerAtMillis,
                recurrence = schedule.recurrence,
                enabled = true,
            )
            val nextAt = config.nextTriggerAfter(now)
            if (nextAt != null) {
                saveSchedule(appContext, schedule.copy(triggerAtMillis = nextAt))
                setAlarm(appContext, schedule.noteId, schedule.label, nextAt, schedule.recurrence)
            } else {
                removeSchedule(appContext, schedule.noteId)
            }
        }
    }

    fun clearAll(context: Context) {
        val appContext = context.applicationContext
        val schedules = loadSchedules(appContext)
        schedules.forEach { cancelForNote(appContext, it.noteId) }
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
    }

    fun handleReminderFired(context: Context, noteId: String) {
        val appContext = context.applicationContext
        val schedule = loadSchedules(appContext).firstOrNull { it.noteId == noteId } ?: return
        if (!schedule.enabled || schedule.recurrence == ReminderRecurrence.NONE) {
            removeSchedule(appContext, noteId)
            return
        }
        val config = NoteReminderConfig(
            triggerAtMillis = schedule.triggerAtMillis,
            recurrence = schedule.recurrence,
            enabled = true,
        )
        val nextAt = config.nextTriggerAfter(System.currentTimeMillis() + 5_000L)
        if (nextAt != null) {
            saveSchedule(appContext, schedule.copy(triggerAtMillis = nextAt))
            setAlarm(appContext, schedule.noteId, schedule.label, nextAt, schedule.recurrence)
        } else {
            removeSchedule(appContext, noteId)
        }
    }

    private fun setAlarm(
        context: Context,
        noteId: String,
        label: String,
        triggerAtMillis: Long,
        recurrence: ReminderRecurrence,
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pending = buildPendingIntent(context, noteId, label, triggerAtMillis, recurrence)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
    }

    private fun buildPendingIntent(
        context: Context,
        noteId: String,
        label: String,
        triggerAtMillis: Long,
        recurrence: ReminderRecurrence,
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.example.ACTION_VAULT_REMINDER"
            putExtra(EXTRA_NOTE_ID, noteId)
            putExtra(EXTRA_LABEL, label)
            putExtra(EXTRA_TRIGGER_AT, triggerAtMillis)
            putExtra(EXTRA_RECURRENCE, recurrence.name)
        }
        val requestCode = noteId.hashCode() and 0x7FFFFFFF
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun loadSchedules(context: Context): List<StoredSchedule> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SCHEDULES, null) ?: return emptyList()
        return runCatching {
            val root = JSONObject(raw)
            buildList {
                root.keys().forEach { key ->
                    val obj = root.optJSONObject(key) ?: return@forEach
                    val recName = obj.optString("rec", ReminderRecurrence.NONE.name)
                    val rec = ReminderRecurrence.entries.firstOrNull { it.name == recName }
                        ?: ReminderRecurrence.NONE
                    add(
                        StoredSchedule(
                            noteId = key,
                            label = obj.optString("label", "Encrypted note"),
                            triggerAtMillis = obj.optLong("at", 0L),
                            recurrence = rec,
                            enabled = obj.optBoolean("en", true),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveSchedule(context: Context, schedule: StoredSchedule) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val root = runCatching { JSONObject(prefs.getString(KEY_SCHEDULES, "{}") ?: "{}") }
            .getOrDefault(JSONObject())
        root.put(
            schedule.noteId,
            JSONObject().apply {
                put("label", schedule.label)
                put("at", schedule.triggerAtMillis)
                put("rec", schedule.recurrence.name)
                put("en", schedule.enabled)
            },
        )
        prefs.edit().putString(KEY_SCHEDULES, root.toString()).apply()
    }

    private fun removeSchedule(context: Context, noteId: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val root = runCatching { JSONObject(prefs.getString(KEY_SCHEDULES, "{}") ?: "{}") }
            .getOrDefault(JSONObject())
        root.remove(noteId)
        prefs.edit().putString(KEY_SCHEDULES, root.toString()).apply()
    }
}
