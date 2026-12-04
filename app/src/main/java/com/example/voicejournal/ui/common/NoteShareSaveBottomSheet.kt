package com.example.voicejournal.ui.common

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.voicejournal.core.export.NoteExportFormat
import com.example.voicejournal.core.export.NoteExportManager
import com.example.voicejournal.core.export.NoteExportPayload
import com.example.voicejournal.ui.theme.JournalModalDefaults
import com.example.voicejournal.ui.theme.JournalSheetDragHandle
import com.example.voicejournal.ui.theme.JournalSheetHeader
import com.example.voicejournal.ui.theme.Variables
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Stable
class NoteShareSaveController(
    internal val onOpen: (NoteExportPayload) -> Unit
) {
    fun open(payload: NoteExportPayload) = onOpen(payload)
}

/**
 * Registers SAF Save As launchers (PDF / TXT / MD / HTML) and renders [NoteShareSaveBottomSheet]
 * whenever [NoteShareSaveController.open] is invoked.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberNoteShareSaveHost(
    onStatusMessage: (String) -> Unit
): NoteShareSaveController {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activePayload by remember { mutableStateOf<NoteExportPayload?>(null) }
    var pendingSavePayload by remember { mutableStateOf<NoteExportPayload?>(null) }
    var pendingSaveFormat by remember { mutableStateOf<NoteExportFormat?>(null) }
    var pendingSuggestedName by remember { mutableStateOf("") }

    fun handlePickedUri(uri: android.net.Uri?) {
        val payload = pendingSavePayload
        val format = pendingSaveFormat
        val suggestedName = pendingSuggestedName
        pendingSavePayload = null
        pendingSaveFormat = null
        pendingSuggestedName = ""
        if (uri == null || payload == null || format == null) return

        scope.launch {
            val result = withContext(Dispatchers.IO) {
                NoteExportManager.saveToUri(context, uri, payload, format)
            }
            result.fold(
                onSuccess = { onStatusMessage("Saved as $suggestedName") },
                onFailure = { err -> onStatusMessage(err.message ?: "Failed to save note") }
            )
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(NoteExportFormat.PDF.mimeType)
    ) { handlePickedUri(it) }

    val saveTextLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(NoteExportFormat.TEXT.mimeType)
    ) { handlePickedUri(it) }

    val saveMarkdownLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(NoteExportFormat.MARKDOWN.mimeType)
    ) { handlePickedUri(it) }

    val saveHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(NoteExportFormat.HTML.mimeType)
    ) { handlePickedUri(it) }

    fun launchSaveAs(payload: NoteExportPayload, format: NoteExportFormat) {
        val fileName = NoteExportManager.suggestedFileName(payload, format)
        pendingSavePayload = payload
        pendingSaveFormat = format
        pendingSuggestedName = fileName
        activePayload = null
        when (format) {
            NoteExportFormat.PDF -> savePdfLauncher.launch(fileName)
            NoteExportFormat.TEXT -> saveTextLauncher.launch(fileName)
            NoteExportFormat.MARKDOWN -> saveMarkdownLauncher.launch(fileName)
            NoteExportFormat.HTML -> saveHtmlLauncher.launch(fileName)
        }
    }

    val payload = activePayload
    if (payload != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        NoteShareSaveBottomSheet(
            noteTitle = payload.displayTitle,
            hasAudio = payload.hasExistingAudioFile,
            sheetState = sheetState,
            onDismissRequest = { activePayload = null },
            onShareText = {
                activePayload = null
                runCatching {
                    context.startActivity(NoteExportManager.createShareTextChooser(payload))
                }.onFailure {
                    onStatusMessage("Unable to open share sheet")
                }
            },
            onShareFile = { format ->
                activePayload = null
                scope.launch {
                    val chooserResult = withContext(Dispatchers.IO) {
                        NoteExportManager.createShareFileChooser(context, payload, format)
                    }
                    chooserResult.fold(
                        onSuccess = { intent ->
                            runCatching { context.startActivity(intent) }
                                .onFailure { onStatusMessage("Unable to open share sheet") }
                        },
                        onFailure = { err ->
                            onStatusMessage(err.message ?: "Failed to prepare file for sharing")
                        }
                    )
                }
            },
            onShareAudio = {
                activePayload = null
                scope.launch {
                    val chooserResult = withContext(Dispatchers.IO) {
                        NoteExportManager.createShareAudioChooser(context, payload)
                    }
                    chooserResult.fold(
                        onSuccess = { intent ->
                            runCatching { context.startActivity(intent) }
                                .onFailure { onStatusMessage("Unable to share audio") }
                        },
                        onFailure = { err ->
                            onStatusMessage(err.message ?: "Voice recording unavailable")
                        }
                    )
                }
            },
            onSaveAs = { format ->
                launchSaveAs(payload, format)
            }
        )
    }

    return remember {
        NoteShareSaveController(onOpen = { activePayload = it })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteShareSaveBottomSheet(
    noteTitle: String,
    hasAudio: Boolean,
    sheetState: androidx.compose.material3.SheetState,
    onDismissRequest: () -> Unit,
    onShareText: () -> Unit,
    onShareFile: (NoteExportFormat) -> Unit,
    onShareAudio: () -> Unit,
    onSaveAs: (NoteExportFormat) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = JournalModalDefaults.SheetShape,
        containerColor = JournalModalDefaults.ContainerColor,
        contentColor = JournalModalDefaults.TextColor,
        scrimColor = JournalModalDefaults.ScrimColor,
        dragHandle = { JournalSheetDragHandle() }
    ) {
        NoteShareSaveSheetContent(
            noteTitle = noteTitle,
            hasAudio = hasAudio,
            onShareText = onShareText,
            onShareFile = onShareFile,
            onShareAudio = onShareAudio,
            onSaveAs = onSaveAs
        )
    }
}

@Composable
internal fun NoteShareSaveSheetContent(
    noteTitle: String,
    hasAudio: Boolean,
    onShareText: () -> Unit,
    onShareFile: (NoteExportFormat) -> Unit,
    onShareAudio: () -> Unit,
    onSaveAs: (NoteExportFormat) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .testTag("note_share_save_sheet"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            JournalSheetHeader(
                title = "Share & Save As",
                subtitle = noteTitle
            )
        }

        item {
            SectionLabel("Share Note")
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = JournalModalDefaults.SoftCardColor,
                border = BorderStroke(1.dp, JournalModalDefaults.SubtleBorderColor)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    ShareSaveActionRow(
                        title = "Share as Text",
                        subtitle = "Send note via Messages, WhatsApp, or Email",
                        icon = Icons.Default.Share,
                        tag = "share_as_text_row",
                        onClick = onShareText
                    )
                    HorizontalDivider(color = JournalModalDefaults.SubtleBorderColor)
                    ShareSaveActionRow(
                        title = "Share as PDF",
                        subtitle = "Export a styled PDF and send to another app",
                        icon = Icons.Default.PictureAsPdf,
                        tag = "share_as_pdf_row",
                        onClick = { onShareFile(NoteExportFormat.PDF) }
                    )
                    if (hasAudio) {
                        HorizontalDivider(color = JournalModalDefaults.SubtleBorderColor)
                        ShareSaveActionRow(
                            title = "Share Voice Recording",
                            subtitle = "Send the attached audio file",
                            icon = Icons.Default.GraphicEq,
                            tag = "share_audio_row",
                            onClick = onShareAudio
                        )
                    }
                }
            }
        }

        item {
            SectionLabel("Save As File")
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = JournalModalDefaults.SoftCardColor,
                border = BorderStroke(1.dp, JournalModalDefaults.SubtleBorderColor)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    ShareSaveActionRow(
                        title = NoteExportFormat.PDF.label,
                        subtitle = NoteExportFormat.PDF.description,
                        icon = Icons.Default.PictureAsPdf,
                        tag = "save_as_pdf_row",
                        onClick = { onSaveAs(NoteExportFormat.PDF) }
                    )
                    HorizontalDivider(color = JournalModalDefaults.SubtleBorderColor)
                    ShareSaveActionRow(
                        title = NoteExportFormat.TEXT.label,
                        subtitle = NoteExportFormat.TEXT.description,
                        icon = Icons.Default.Description,
                        tag = "save_as_txt_row",
                        onClick = { onSaveAs(NoteExportFormat.TEXT) }
                    )
                    HorizontalDivider(color = JournalModalDefaults.SubtleBorderColor)
                    ShareSaveActionRow(
                        title = NoteExportFormat.MARKDOWN.label,
                        subtitle = NoteExportFormat.MARKDOWN.description,
                        icon = Icons.Default.Article,
                        tag = "save_as_md_row",
                        onClick = { onSaveAs(NoteExportFormat.MARKDOWN) }
                    )
                    HorizontalDivider(color = JournalModalDefaults.SubtleBorderColor)
                    ShareSaveActionRow(
                        title = NoteExportFormat.HTML.label,
                        subtitle = NoteExportFormat.HTML.description,
                        icon = Icons.Default.Code,
                        tag = "save_as_html_row",
                        onClick = { onSaveAs(NoteExportFormat.HTML) }
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.SemiBold,
            color = Variables.SchemesOnSurfaceVariant
        ),
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun ShareSaveActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = Variables.SchemesPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium,
                    color = Variables.SchemesOnSurface
                )
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Variables.SchemesOnSurfaceVariant,
                    fontSize = 12.sp
                )
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = Variables.SchemesOnSurfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.size(20.dp)
        )
    }
}
