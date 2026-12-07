package com.toby1907.jorie.ui.main.AddVoiceNote.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.toby1907.jorie.core.media.JournalMediaStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun FileChooser(
    onOk: () -> Unit,
    saveSelectedUris: (List<String>) -> Unit,
    fileChooserState: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents(),
        onResult = { uris ->
            if (uris.isEmpty()) {
                Toast.makeText(context, "No file selected", Toast.LENGTH_SHORT).show()
                onOk()
            } else {
                scope.launch {
                    val persisted = withContext(Dispatchers.IO) {
                        JournalMediaStorage.persistPickedUris(context, uris)
                    }
                    if (persisted.isNotEmpty()) {
                        saveSelectedUris(persisted)
                    }
                    onOk()
                }
            }
        }
    )

    LaunchedEffect(key1 = fileChooserState) {
        if (fileChooserState) {
            launcher.launch("image/*")
        }
    }
}
