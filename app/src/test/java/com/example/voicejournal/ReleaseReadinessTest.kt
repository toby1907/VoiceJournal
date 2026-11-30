package com.example.voicejournal

import android.Manifest
import android.os.Build
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseReadinessTest {

    @Test
    fun requiredRuntimePermissions_android13Plus_excludesAudioMediaAndLegacyStorage() {
        val perms = requiredRuntimePermissionsForSdk(Build.VERSION_CODES.TIRAMISU)
        assertEquals(
            listOf(
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.CAMERA,
                Manifest.permission.READ_MEDIA_IMAGES,
            ),
            perms
        )
        assertFalse(perms.contains(Manifest.permission.READ_MEDIA_AUDIO))
        assertFalse(perms.contains(Manifest.permission.WRITE_EXTERNAL_STORAGE))
    }

    @Test
    fun requiredRuntimePermissions_android10To12_neverRequestsWriteExternalStorage() {
        for (sdk in listOf(Build.VERSION_CODES.Q, Build.VERSION_CODES.R, Build.VERSION_CODES.S, Build.VERSION_CODES.S_V2)) {
            val perms = requiredRuntimePermissionsForSdk(sdk)
            assertTrue(perms.contains(Manifest.permission.RECORD_AUDIO))
            assertTrue(perms.contains(Manifest.permission.CAMERA))
            assertTrue(perms.contains(Manifest.permission.READ_EXTERNAL_STORAGE))
            assertFalse("SDK $sdk must not request WRITE_EXTERNAL_STORAGE", perms.contains(Manifest.permission.WRITE_EXTERNAL_STORAGE))
        }
    }

    @Test
    fun requiredRuntimePermissions_android9AndBelow_includesWriteExternalStorage() {
        val perms = requiredRuntimePermissionsForSdk(Build.VERSION_CODES.P)
        assertTrue(perms.contains(Manifest.permission.WRITE_EXTERNAL_STORAGE))
        assertTrue(perms.contains(Manifest.permission.READ_EXTERNAL_STORAGE))
    }
}
