package com.example.services

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.example.data.model.NoteImageAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Compresses images picked via Android's zero-permission Photo Picker into
 * compact JPEG payloads ready for AES-256-GCM encryption inside the note envelope.
 * Never requests broad storage/media permissions.
 */
object ImageAttachmentService {
    private const val MAX_INITIAL_DIM = 1024
    private const val TARGET_MAX_BYTES = 140_000
    private const val MAX_INPUT_BYTES = 50L * 1024L * 1024L

    suspend fun loadAndCompress(
        context: Context,
        uri: Uri,
    ): Result<NoteImageAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val displayName = resolveName(context, uri) ?: "Image_${System.currentTimeMillis() % 10_000}.jpg"
            val tempFile = File.createTempFile("cv_pick_", ".img", context.cacheDir)

            try {
                // 1. Copy the picked URI once so bounds, decode, and EXIF work even on one-shot/cloud streams
                val inputStream = resolver.openInputStream(uri)
                    ?: error("Unable to open selected image")
                inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var copied = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            copied += read
                            if (copied > MAX_INPUT_BYTES) {
                                error("Selected image is too large (max 50 MB)")
                            }
                            output.write(buffer, 0, read)
                        }
                        output.flush()
                    }
                }

                if (tempFile.length() == 0L) {
                    error("Selected image file is empty")
                }

                // 2. Read bounds first to avoid OOM on large photos (decodeFile returns null when inJustDecodeBounds=true)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(tempFile.absolutePath, bounds)

                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    error("Selected file is not a valid image")
                }

                val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_INITIAL_DIM)
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = BitmapFactory.decodeFile(tempFile.absolutePath, decodeOpts)
                    ?: error("Failed to decode image")

                // 3. Apply EXIF orientation if present
                val rotated = applyExifRotation(tempFile, decoded)
                if (rotated !== decoded) decoded.recycle()

                // 4. Iteratively scale/compress until safely under Firestore-friendly threshold
                var currentBitmap = scaleDownIfNeeded(rotated, MAX_INITIAL_DIM)
                if (currentBitmap !== rotated) rotated.recycle()

                var quality = 76
                var jpegBytes: ByteArray
                val out = ByteArrayOutputStream()
                while (true) {
                    out.reset()
                    currentBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    jpegBytes = out.toByteArray()
                    if (jpegBytes.size <= TARGET_MAX_BYTES || (quality <= 42 && max(currentBitmap.width, currentBitmap.height) <= 640)) {
                        break
                    }
                    if (quality > 48) {
                        quality -= 12
                    } else {
                        val nextDim = (max(currentBitmap.width, currentBitmap.height) * 0.78f).roundToInt().coerceAtLeast(480)
                        val scaled = scaleDownIfNeeded(currentBitmap, nextDim)
                        if (scaled !== currentBitmap) {
                            currentBitmap.recycle()
                            currentBitmap = scaled
                        } else {
                            break
                        }
                    }
                }
                currentBitmap.recycle()

                NoteImageAttachment(
                    id = UUID.randomUUID().toString(),
                    name = displayName.take(60),
                    mimeType = "image/jpeg",
                    base64Data = Base64.encodeToString(jpegBytes, Base64.NO_WRAP),
                    sizeBytes = jpegBytes.size,
                    addedAt = System.currentTimeMillis(),
                )
            } finally {
                tempFile.delete()
            }
        }
    }

    fun decodeBitmap(attachment: NoteImageAttachment): Bitmap? {
        return runCatching {
            val bytes = Base64.decode(attachment.base64Data, Base64.NO_WRAP)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    fun formatByteSize(bytes: Int): String {
        return when {
            bytes >= 1024 -> "${(bytes / 1024f).roundToInt()} KB"
            else -> "$bytes B"
        }
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        var longest = max(width, height)
        while (longest / inSampleSize > maxDim * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        val w = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    private fun applyExifRotation(imageFile: File, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            ExifInterface(imageFile.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun resolveName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }
}
