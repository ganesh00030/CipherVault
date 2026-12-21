package com.example.services

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.ReminderRecurrence

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val noteId = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE_ID).orEmpty()
        if (noteId.isBlank()) return

        val label = intent.getStringExtra(ReminderScheduler.EXTRA_LABEL)
            ?.takeIf { it.isNotBlank() } ?: "Encrypted note"
        val recName = intent.getStringExtra(ReminderScheduler.EXTRA_RECURRENCE)
            ?: ReminderRecurrence.NONE.name
        val recurrence = ReminderRecurrence.entries.firstOrNull { it.name == recName }
            ?: ReminderRecurrence.NONE

        ReminderScheduler.ensureNotificationChannel(context)

        val canPost = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED

        if (canPost) {
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPending = PendingIntent.getActivity(
                context,
                noteId.hashCode() and 0x7FFFFFFF,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val publicVersion = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("CipherVault")
                .setContentText("You have a reminder due")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()

            val bodyText = if (recurrence == ReminderRecurrence.NONE) {
                "Tap to unlock and view your encrypted note."
            } else {
                "Repeats ${recurrence.label.lowercase()} · Tap to unlock and view."
            }

            val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Reminder: $label")
                .setContentText(bodyText)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(publicVersion)
                .setContentIntent(contentPending)
                .build()

            NotificationManagerCompat.from(context)
                .notify(noteId.hashCode() and 0x7FFFFFFF, notification)
        }

        // Automatically schedule next occurrence if recurring
        ReminderScheduler.handleReminderFired(context, noteId)
    }
}
