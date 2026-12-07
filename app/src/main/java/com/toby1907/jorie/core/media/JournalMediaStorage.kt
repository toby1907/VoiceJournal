package com.toby1907.jorie.core.media

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import android.webkit.MimeTypeMap
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

/**
 * Persists user-selected or camera-captured photos into Jorie's private app storage
 * (`filesDir/journal_images/`).
 *
 * Copying selected photos into app-private storage ensures attached journal images remain
 * readable across app restarts without requesting broad device storage or photo-library
 * permissions (`READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_EXTERNAL_STORAGE`, or
 * `WRITE_EXTERNAL_STORAGE`).
 */
object JournalMediaStorage {

    private const val TAG = "JournalMediaStorage"
    internal const val IMAGES_DIR_NAME = "journal_images"
    private const val FILENAME_FORMAT = "yyyyMMdd_HHmmss_SSS"

    fun imagesDirectory(context: Context): File {
        val dir = File(context.filesDir, IMAGES_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    /**
     * Copies each user-picked [Uri] (from Android Photo Picker or system file chooser)
     * into app-private storage and returns stable `file://` URI strings.
     */
    fun persistPickedUris(context: Context, uris: List<Uri>): List<String> {
        return uris.mapNotNull { uri -> persistPickedUri(context, uri) }
    }

    /**
     * Copies a single user-picked [Uri] into app-private storage.
     */
    fun persistPickedUri(context: Context, uri: Uri): String? {
        val imagesDir = imagesDirectory(context)

        // Already persisted in our private directory
        if (uri.scheme == "file") {
            val existingPath = uri.path
            if (existingPath != null && File(existingPath).parentFile?.canonicalPath == imagesDir.canonicalPath) {
                return uri.toString()
            }
        }

        val mimeType = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        val extension = resolveExtension(mimeType)
        val fileName = "img_${UUID.randomUUID()}.$extension"
        val destFile = File(imagesDir, fileName)

        return try {
            val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
                true
            } ?: false

            if (copied && destFile.exists() && destFile.length() > 0L) {
                Uri.fromFile(destFile).toString()
            } else {
                destFile.delete()
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist picked image URI: $uri", e)
            destFile.delete()
            null
        }
    }

    /**
     * Saves a camera-captured [Bitmap] into app-private storage as JPEG and returns
     * its `file://` URI string. Requires zero external storage permissions on all API levels.
     */
    fun saveCapturedBitmap(context: Context, bitmap: Bitmap): String? {
        val imagesDir = imagesDirectory(context)
        val timestamp = SimpleDateFormat(FILENAME_FORMAT, Locale.US)
            .format(System.currentTimeMillis())
        val shortId = UUID.randomUUID().toString().substring(0, 8)
        val destFile = File(imagesDir, "cam_${timestamp}_$shortId.jpg")

        return try {
            FileOutputStream(destFile).use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, output)
            }
            if (destFile.exists() && destFile.length() > 0L) {
                Uri.fromFile(destFile).toString()
            } else {
                destFile.delete()
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save captured photo", e)
            destFile.delete()
            null
        }
    }

    internal fun resolveExtension(mimeType: String?): String {
        val normalized = mimeType?.lowercase(Locale.US)?.trim().orEmpty()
        return when (normalized) {
            "image/jpeg", "image/jpg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "image/heic" -> "heic"
            "image/heif" -> "heif"
            else -> MimeTypeMap.getSingleton()
                .getExtensionFromMimeType(normalized)
                ?.takeIf { it.isNotBlank() && it.all(Char::isLetterOrDigit) }
                ?: "jpg"
        }
    }
}
