package com.toby1907.jorie.core.media

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class JournalMediaStorageTest {

    @Test
    fun resolveExtension_mapsCommonImageMimeTypes() {
        assertEquals("jpg", JournalMediaStorage.resolveExtension("image/jpeg"))
        assertEquals("png", JournalMediaStorage.resolveExtension("image/png"))
        assertEquals("webp", JournalMediaStorage.resolveExtension("image/webp"))
        assertEquals("heic", JournalMediaStorage.resolveExtension("image/heic"))
        assertEquals("jpg", JournalMediaStorage.resolveExtension(null))
        assertEquals("jpg", JournalMediaStorage.resolveExtension(""))
    }

    @Test
    fun saveCapturedBitmap_writesNonEmptyJpegIntoAppPrivateStorage() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)

        val savedUriString = JournalMediaStorage.saveCapturedBitmap(context, bitmap)
        assertNotNull(savedUriString)

        val uri = Uri.parse(savedUriString)
        assertEquals("file", uri.scheme)
        val savedFile = File(requireNotNull(uri.path))
        assertTrue(savedFile.exists())
        assertTrue(savedFile.length() > 0L)
        assertEquals(
            JournalMediaStorage.imagesDirectory(context).canonicalPath,
            savedFile.parentFile?.canonicalPath
        )
    }

    @Test
    fun persistPickedUri_copiesExternalFileUriIntoAppPrivateStorage() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sourceFile = File(context.cacheDir, "sample_pick.png").apply {
            writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
        }
        val sourceUri = Uri.fromFile(sourceFile)

        val persisted = JournalMediaStorage.persistPickedUris(context, listOf(sourceUri))
        assertEquals(1, persisted.size)

        val copiedFile = File(requireNotNull(Uri.parse(persisted.first()).path))
        assertTrue(copiedFile.exists())
        assertEquals(sourceFile.length(), copiedFile.length())
        assertEquals(
            JournalMediaStorage.imagesDirectory(context).canonicalPath,
            copiedFile.parentFile?.canonicalPath
        )

        // Calling again on an already-persisted URI returns it unchanged without duplicating
        val secondPass = JournalMediaStorage.persistPickedUri(context, Uri.parse(persisted.first()))
        assertEquals(persisted.first(), secondPass)
    }
}
