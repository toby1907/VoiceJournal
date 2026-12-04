package com.example.voicejournal

import android.Manifest
import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.example.voicejournal.bible.data.BiblePreferencesRepository
import com.example.voicejournal.bible.data.BibleUserPreferences
import com.example.voicejournal.ui.MyAppNavHost
import com.example.voicejournal.ui.main.AddVoiceNote.components.SetStatusBarContentColor
import com.example.voicejournal.ui.main.snackbar.ObserveAsEvents
import com.example.voicejournal.ui.main.snackbar.SnackbarController
import com.example.voicejournal.ui.theme.JournalModalDefaults
import com.example.voicejournal.ui.theme.Variables
import com.example.voicejournal.ui.theme.VoiceJournalTheme
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

private const val USER_PREFERENCES_NAME = "user_preferences"
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = USER_PREFERENCES_NAME)

/**
 * Computes the minimal set of runtime permissions valid for [sdkInt].
 * Avoids requesting WRITE_EXTERNAL_STORAGE on Android 10+ (API 29+) and removes unused READ_MEDIA_AUDIO.
 */
internal fun requiredRuntimePermissionsForSdk(sdkInt: Int): List<String> {
    return when {
        sdkInt >= Build.VERSION_CODES.TIRAMISU -> listOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CAMERA,
            Manifest.permission.READ_MEDIA_IMAGES,
        )
        sdkInt >= Build.VERSION_CODES.Q -> listOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CAMERA,
            Manifest.permission.READ_EXTERNAL_STORAGE,
        )
        else -> listOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CAMERA,
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
        )
    }
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalPermissionsApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            VoiceJournalTheme {
                val snackbarHostState = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()
                ObserveAsEvents(
                    flow = SnackbarController.events,
                    snackbarHostState
                ) { event ->
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()

                        val result = snackbarHostState.showSnackbar(
                            message = event.message,
                            actionLabel = event.action?.name,
                            duration = SnackbarDuration.Short
                        )

                        if (result == SnackbarResult.ActionPerformed) {
                            event.action?.action?.invoke()
                        }
                    }
                }

                val permissionsList = remember {
                    requiredRuntimePermissionsForSdk(Build.VERSION.SDK_INT)
                }
                val multiplePermissionsState = rememberMultiplePermissionsState(permissionsList)
                var permissionsSkipped by rememberSaveable { mutableStateOf(false) }

                val biblePrefsRepo = remember { BiblePreferencesRepository(applicationContext) }
                val biblePrefs: BibleUserPreferences? by biblePrefsRepo.preferences.collectAsState(initial = null)

                when {
                    !multiplePermissionsState.allPermissionsGranted && !permissionsSkipped -> {
                        PermissionsOnboardingScreen(
                            onGrantPermissions = {
                                multiplePermissionsState.launchMultiplePermissionRequest()
                            },
                            onContinueWithoutPermissions = {
                                permissionsSkipped = true
                            }
                        )
                    }

                    biblePrefs == null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Variables.SchemesSurface)
                        )
                    }

                    biblePrefs?.hasCompletedPersonalization == false -> {
                        PersonalizeJorieScreen(
                            onContinue = { enableBible ->
                                scope.launch {
                                    biblePrefsRepo.completePersonalization(enableBible = enableBible)
                                }
                            }
                        )
                    }

                    else -> {
                        Scaffold(
                            snackbarHost = {
                                SnackbarHost(hostState = snackbarHostState)
                            },
                            contentWindowInsets = WindowInsets.navigationBars,
                            modifier = Modifier.fillMaxSize()
                        ) { innerPadding ->
                            MyAppNavHost(
                                Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionsOnboardingScreen(
    onGrantPermissions: () -> Unit,
    onContinueWithoutPermissions: () -> Unit,
) {
    SetStatusBarContentColor(true)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Variables.SchemesSurface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = Variables.SchemesSurface,
            border = BorderStroke(1.dp, Variables.SchemesPrimaryContainer)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Variables.SchemesPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = Variables.SchemesOnPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Text(
                    text = "Welcome to Jorie",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = Variables.SchemesOnPrimaryContainer
                    ),
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Allow optional access below to record voice notes and attach photos to your private journal. Your entries stay on your device.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Variables.SchemesOnSurfaceVariant
                    ),
                    textAlign = TextAlign.Center
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PermissionBenefitRow(
                        icon = Icons.Default.Mic,
                        title = "Microphone",
                        description = "Record voice memos right inside your journal entries."
                    )
                    PermissionBenefitRow(
                        icon = Icons.Default.PhotoLibrary,
                        title = "Photos",
                        description = "Attach favorite memories from your photo library."
                    )
                    PermissionBenefitRow(
                        icon = Icons.Default.CameraAlt,
                        title = "Camera",
                        description = "Snap photos directly into a journal page."
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onGrantPermissions,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Variables.SchemesPrimary,
                        contentColor = Variables.SchemesOnPrimary
                    )
                ) {
                    Text(
                        text = "Allow Permissions",
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                TextButton(
                    onClick = onContinueWithoutPermissions,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Continue without permissions",
                        color = Variables.SchemesPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionBenefitRow(
    icon: ImageVector,
    title: String,
    description: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Variables.SchemesPrimaryContainer.copy(alpha = 0.45f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Variables.SchemesPrimaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Variables.SchemesPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = Variables.SchemesOnPrimaryContainer
                )
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Variables.SchemesOnSurfaceVariant
                )
            )
        }
    }
}

@Composable
internal fun PersonalizeJorieScreen(
    onContinue: (enableBibleCompanion: Boolean) -> Unit
) {
    SetStatusBarContentColor(true)
    var enableBibleCompanion by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Variables.SchemesSurface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
            .testTag("personalize_jorie_screen"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = Variables.SchemesSurface,
            border = BorderStroke(1.dp, Variables.SchemesPrimaryContainer)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Variables.SchemesPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = Variables.SchemesOnPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Text(
                    text = "Personalize Jorie",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = Variables.SchemesOnPrimaryContainer
                    ),
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Choose how you’d like to use your journal. You can change optional features anytime in Settings.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Variables.SchemesOnSurfaceVariant
                    ),
                    textAlign = TextAlign.Center
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Core journaling feature (always included)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Variables.SchemesPrimaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, JournalModalDefaults.SubtleBorderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Variables.SchemesPrimaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = null,
                                    tint = Variables.SchemesPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Voice & Rich-Text Journal",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = Variables.SchemesOnPrimaryContainer
                                    )
                                )
                                Text(
                                    text = "Private notes, voice memos, photos, calendar & locks.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Variables.SchemesOnSurfaceVariant
                                    )
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Included",
                                tint = Variables.SchemesPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Optional Offline Bible Companion (OFF by default — opt-in)
                    Surface(
                        onClick = { enableBibleCompanion = !enableBibleCompanion },
                        shape = RoundedCornerShape(14.dp),
                        color = if (enableBibleCompanion) {
                            JournalModalDefaults.ActiveCardColor
                        } else {
                            JournalModalDefaults.SoftCardColor
                        },
                        border = BorderStroke(
                            width = if (enableBibleCompanion) 1.25.dp else 1.dp,
                            color = if (enableBibleCompanion) {
                                Variables.SchemesPrimary
                            } else {
                                JournalModalDefaults.SubtleBorderColor
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Variables.SchemesPrimaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = Variables.SchemesPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Offline Bible Companion",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = Variables.SchemesOnPrimaryContainer
                                    )
                                )
                                Text(
                                    text = "Optional Bible tab (WEB & KJV) & scripture links in notes.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Variables.SchemesOnSurfaceVariant
                                    )
                                )
                            }
                            Switch(
                                checked = enableBibleCompanion,
                                onCheckedChange = { enableBibleCompanion = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Variables.SchemesOnPrimary,
                                    checkedTrackColor = Variables.SchemesPrimary,
                                    uncheckedThumbColor = Variables.SchemesOnSurfaceVariant,
                                    uncheckedTrackColor = Variables.SchemesSurface
                                ),
                                modifier = Modifier.testTag("onboarding_bible_toggle")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = { onContinue(enableBibleCompanion) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_start_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Variables.SchemesPrimary,
                        contentColor = Variables.SchemesOnPrimary
                    )
                ) {
                    Text(
                        text = "Start Journaling",
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}
