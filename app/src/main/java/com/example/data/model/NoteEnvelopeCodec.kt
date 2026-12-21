package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

enum class ReminderRecurrence(val label: String, val shortLabel: String) {
    NONE("Once", "Once"),
    DAILY("Daily", "Daily"),
    WEEKLY("Weekly", "Weekly"),
    MONTHLY("Monthly", "Monthly"),
    YEARLY("Yearly", "Yearly"),
}

data class NoteImageAttachment(
    val id: String,
    val name: String,
    val mimeType: String = "image/jpeg",
    val base64Data: String,
    val sizeBytes: Int,
    val addedAt: Long,
)

data class NoteReminderConfig(
    val triggerAtMillis: Long,
    val recurrence: ReminderRecurrence = ReminderRecurrence.NONE,
    val enabled: Boolean = true,
) {
    fun nextTriggerAfter(nowMillis: Long): Long? {
        if (!enabled) return null
        if (triggerAtMillis > nowMillis) return triggerAtMillis
        if (recurrence == ReminderRecurrence.NONE) return null
        val cal = Calendar.getInstance().apply { timeInMillis = triggerAtMillis }
        var guard = 0
        while (cal.timeInMillis <= nowMillis && guard < 2000) {
            when (recurrence) {
                ReminderRecurrence.NONE -> return null
                ReminderRecurrence.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
                ReminderRecurrence.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
                ReminderRecurrence.MONTHLY -> cal.add(Calendar.MONTH, 1)
                ReminderRecurrence.YEARLY -> cal.add(Calendar.YEAR, 1)
            }
            guard++
        }
        return if (cal.timeInMillis > nowMillis) cal.timeInMillis else null
    }
}

data class UnpackedNoteContent(
    val textBody: String,
    val images: List<NoteImageAttachment>,
    val reminder: NoteReminderConfig?,
)

/**
 * Encodes encrypted image attachments and recurring reminder metadata inside the
 * note body envelope so they remain 100% AES-256-GCM encrypted (for both master-key
 * and dedicated-PIN notes) and sync seamlessly to Firestore & `.enc.json` backups
 * without requiring database schema migrations or security rule changes.
 */
object NoteEnvelopeCodec {
    private const val META_START = "\n\n<!--CIPHERVAULT_META:"
    private const val META_END = "-->"

    const val MAX_ATTACHMENTS_PER_NOTE = 4

    fun unpack(rawBody: String): UnpackedNoteContent {
        val startIdx = rawBody.lastIndexOf(META_START)
        if (startIdx == -1 || !rawBody.endsWith(META_END)) {
            return UnpackedNoteContent(
                textBody = rawBody,
                images = emptyList(),
                reminder = null,
            )
        }
        val jsonStart = startIdx + META_START.length
        val jsonEnd = rawBody.length - META_END.length
        if (jsonStart >= jsonEnd) {
            return UnpackedNoteContent(
                textBody = rawBody,
                images = emptyList(),
                reminder = null,
            )
        }
        val jsonString = rawBody.substring(jsonStart, jsonEnd)
        return runCatching {
            val root = JSONObject(jsonString)
            val images = mutableListOf<NoteImageAttachment>()
            val arr = root.optJSONArray("images")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val data = obj.optString("d")
                    if (data.isBlank()) continue
                    images += NoteImageAttachment(
                        id = obj.optString("id"),
                        name = obj.optString("n", "Attachment"),
                        mimeType = obj.optString("m", "image/jpeg"),
                        base64Data = data,
                        sizeBytes = obj.optInt("s", 0),
                        addedAt = obj.optLong("t", 0L),
                    )
                }
            }
            val remObj = root.optJSONObject("reminder")
            val reminder = if (remObj != null && remObj.has("at")) {
                val recName = remObj.optString("rec", ReminderRecurrence.NONE.name)
                val recurrence = ReminderRecurrence.entries.firstOrNull { it.name == recName }
                    ?: ReminderRecurrence.NONE
                NoteReminderConfig(
                    triggerAtMillis = remObj.optLong("at"),
                    recurrence = recurrence,
                    enabled = remObj.optBoolean("en", true),
                )
            } else {
                null
            }
            UnpackedNoteContent(
                textBody = rawBody.substring(0, startIdx),
                images = images,
                reminder = reminder,
            )
        }.getOrElse {
            UnpackedNoteContent(
                textBody = rawBody,
                images = emptyList(),
                reminder = null,
            )
        }
    }

    fun pack(
        textBody: String,
        images: List<NoteImageAttachment>,
        reminder: NoteReminderConfig?,
    ): String {
        val cleanText = unpack(textBody).textBody
        if (images.isEmpty() && reminder == null) {
            return cleanText
        }
        val root = JSONObject()
        if (images.isNotEmpty()) {
            val arr = JSONArray()
            images.take(MAX_ATTACHMENTS_PER_NOTE).forEach { img ->
                arr.put(
                    JSONObject().apply {
                        put("id", img.id)
                        put("n", img.name)
                        put("m", img.mimeType)
                        put("d", img.base64Data)
                        put("s", img.sizeBytes)
                        put("t", img.addedAt)
                    },
                )
            }
            root.put("images", arr)
        }
        if (reminder != null) {
            root.put(
                "reminder",
                JSONObject().apply {
                    put("at", reminder.triggerAtMillis)
                    put("rec", reminder.recurrence.name)
                    put("en", reminder.enabled)
                },
            )
        }
        return "$cleanText$META_START$root$META_END"
    }
}
