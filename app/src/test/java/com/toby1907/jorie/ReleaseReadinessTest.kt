package com.toby1907.jorie

import android.Manifest
import android.os.Build
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ReleaseReadinessTest {

    @Test
    fun requiredRuntimePermissions_allSupportedSdks_onlyRequestsMicAndCamera() {
        val sdks = listOf(
            Build.VERSION_CODES.N,
            Build.VERSION_CODES.P,
            Build.VERSION_CODES.Q,
            Build.VERSION_CODES.R,
            Build.VERSION_CODES.S,
            Build.VERSION_CODES.TIRAMISU,
            Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            Build.VERSION_CODES.VANILLA_ICE_CREAM,
            36,
        )
        for (sdk in sdks) {
            val perms = requiredRuntimePermissionsForSdk(sdk)
            assertEquals(
                "SDK $sdk should only request RECORD_AUDIO and CAMERA",
                listOf(
                    Manifest.permission.RECORD_AUDIO,
                    Manifest.permission.CAMERA,
                ),
                perms
            )
            assertFalse("SDK $sdk must not request READ_MEDIA_IMAGES", perms.contains(Manifest.permission.READ_MEDIA_IMAGES))
            assertFalse("SDK $sdk must not request READ_MEDIA_VIDEO", perms.contains(Manifest.permission.READ_MEDIA_VIDEO))
            assertFalse("SDK $sdk must not request READ_MEDIA_AUDIO", perms.contains(Manifest.permission.READ_MEDIA_AUDIO))
            assertFalse("SDK $sdk must not request READ_EXTERNAL_STORAGE", perms.contains(Manifest.permission.READ_EXTERNAL_STORAGE))
            assertFalse("SDK $sdk must not request WRITE_EXTERNAL_STORAGE", perms.contains(Manifest.permission.WRITE_EXTERNAL_STORAGE))
        }
    }
}
