package com.example.voicejournal.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ScaffoldState
import androidx.compose.material.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.voicejournal.Data.model.VoiceJournal
import com.example.voicejournal.R
import com.example.voicejournal.bible.data.BiblePreferencesRepository
import com.example.voicejournal.bible.data.BibleUserPreferences
import com.example.voicejournal.bible.ui.BibleTheme
import com.example.voicejournal.ui.main.AddVoiceNote.components.SetStatusBarContentColor
import com.example.voicejournal.ui.main.calendar.Example8Page
import com.example.voicejournal.ui.main.favourite.FavouriteScreenMain
import com.example.voicejournal.ui.main.mainScreen.NoteList
import com.example.voicejournal.ui.main.mainScreen.VoiceNoteViewModel
import com.example.voicejournal.ui.main.mainScreen.components.BottomNavPanel
import com.example.voicejournal.ui.main.media.MediaScreen
import com.example.voicejournal.ui.theme.JournalDialogIconBadge
import com.example.voicejournal.ui.theme.JournalModalDefaults
import com.example.voicejournal.ui.theme.Variables
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    navController: NavController,
    onNavigateToAddVoice: () -> Unit,
    voiceNoteViewModel: VoiceNoteViewModel,
    snackbarHostState: SnackbarHostState
) {
    Surface(
        color = Color.Transparent
    ) {

        ContentMain(onNavigateToAddVoice, voiceNoteViewModel, navController,snackbarHostState)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContentMain(
    onNavigateToAddVoice: () -> Unit,
    voiceNoteViewModel: VoiceNoteViewModel,
    navController: NavController,
   snackbarHostState: SnackbarHostState
) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val biblePrefsRepo = remember(context) { BiblePreferencesRepository(context.applicationContext) }
    val biblePrefs by biblePrefsRepo.preferences.collectAsState(initial = BibleUserPreferences())
    val showBibleTab = biblePrefs.bibleFeatureEnabled

    val navController2: NavHostController = rememberNavController()
    val subBackStackEntry by navController2.currentBackStackEntryAsState()
    val isBibleTab = showBibleTab && subBackStackEntry?.destination?.route == "bible"
    LaunchedEffect(showBibleTab, subBackStackEntry?.destination?.route) {
        if (!showBibleTab && subBackStackEntry?.destination?.route == "bible") {
            navController2.navigate("home") {
                popUpTo(navController2.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    SetStatusBarContentColor(
        darkIcons = isBibleTab,
        navigationBarColor = if (isBibleTab) BibleTheme.BottomBarBackground else Variables.SchemesPrimaryContainer,
        darkNavigationBarIcons = true
    )

    val voiceNotes = voiceNoteViewModel.state.value
    val voiceNotesList: List<VoiceJournal> = voiceNotes.notes
    val folderOptions = voiceNotesList.mapNotNull { it.folderName?.trim() }
        .filter { it.isNotBlank() }
        .distinctBy { it.lowercase(Locale.getDefault()) }
        .sortedBy { it.lowercase(Locale.getDefault()) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    var folderFilterDialogVisible by remember { mutableStateOf(false) }
    var settingsDialogVisible by remember { mutableStateOf(false) }
    LaunchedEffect(folderOptions, selectedFolder) {
        if (!selectedFolder.isNullOrBlank() && folderOptions.none { it == selectedFolder }) {
            selectedFolder = null
        }
    }
    val filteredHomeNotes = if (selectedFolder.isNullOrBlank()) {
        voiceNotes.notes
    } else {
        voiceNotes.notes.filter { it.folderName?.trim() == selectedFolder }
    }

    val lazyListState = rememberLazyListState()
    Box(
        modifier = Modifier
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {

        if (isBibleTab) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(BibleTheme.Background)
            )
        } else {
            Image(
                contentScale = ContentScale.FillBounds,
                painter = painterResource(id = R.drawable.background),
                contentDescription = "",
                modifier = Modifier.matchParentSize()
            )
        }
        Scaffold(modifier = Modifier.imePadding(),
            contentWindowInsets = if (isBibleTab) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
            topBar = {
                if (!isBibleTab) {
                    JournalTopAppBar(
                        navController = navController,
                        selectedFolder = selectedFolder,
                        onFolderFilterClick = { folderFilterDialogVisible = true },
                        onSettingsClick = { settingsDialogVisible = true }
                    )
                }
            },
            floatingActionButtonPosition = FabPosition.End,
            floatingActionButton = {
                if (!isBibleTab) {
                    FloatingActionButton(
                        modifier = Modifier.shadow(
                            elevation = 6.dp,
                            shape = RoundedCornerShape(size = 18.dp),
                            spotColor = Variables.SchemesPrimary.copy(alpha = 0.45f),
                            ambientColor = Variables.SchemesPrimary.copy(alpha = 0.25f)
                        ),
                        shape = RoundedCornerShape(size = 18.dp),
                        containerColor = Variables.SchemesPrimary,
                        contentColor = Variables.SchemesOnPrimary,
                        onClick = onNavigateToAddVoice
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.add_36),
                            contentDescription = "Add Note"
                        )
                    }
                }
            },
            content = { innerPadding ->
                NavHost(
                    modifier = if (isBibleTab) {
                        Modifier.padding(bottom = innerPadding.calculateBottomPadding())
                    } else {
                        Modifier.padding(innerPadding)
                    },
                    navController = navController2,
                    startDestination = "home"
                ) {
                    composable("home") {
                        NoteListScreen(
                            navController = navController,
                            notes = filteredHomeNotes,
                            allNotes = voiceNotesList,
                            isLoading = voiceNotes.isLoading,
                            selectedFolder = selectedFolder,
                            onClearFolder = { selectedFolder = null },
                            onCreateNote = onNavigateToAddVoice
                        )
                    }
                    composable("favourite") {
                        FavouriteScreenMain(navController = navController)
                    }
                    composable("calendar") {
                        Example8Page(horizontal = true, journals = voiceNotesList, navController = navController)
                    }
                    composable("media") {
                        MediaScreen(navController)
                    }
                    composable("bible") {
                        com.example.voicejournal.bible.ui.BibleHomeScreen(
                            navController = navController,
                            embeddedInMainTab = false
                        )
                    }
                }
            },
            containerColor = Color.Transparent,
            bottomBar = {
                BottomNavPanel(
                    navController2 = navController2,
                    showBibleTab = showBibleTab
                )
            },
            snackbarHost = {
                SnackbarHost(snackbarHostState)

            }
        )
        if (folderFilterDialogVisible) {
            AlertDialog(
                onDismissRequest = { folderFilterDialogVisible = false },
                shape = com.example.voicejournal.ui.theme.JournalModalDefaults.DialogShape,
                containerColor = com.example.voicejournal.ui.theme.JournalModalDefaults.ContainerColor,
                titleContentColor = com.example.voicejournal.ui.theme.JournalModalDefaults.TitleColor,
                textContentColor = com.example.voicejournal.ui.theme.JournalModalDefaults.TextColor,
                icon = {
                    com.example.voicejournal.ui.theme.JournalDialogIconBadge(
                        imageVector = androidx.compose.material.icons.Icons.Default.Folder
                    )
                },
                title = {
                    Text(
                        text = "Filter by folder",
                        style = androidx.compose.material3.MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Variables.SchemesOnPrimaryContainer
                        )
                    )
                },
                text = {
                    androidx.compose.foundation.layout.Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val allSelected = selectedFolder == null
                        Surface(
                            onClick = {
                                selectedFolder = null
                                folderFilterDialogVisible = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (allSelected) {
                                com.example.voicejournal.ui.theme.JournalModalDefaults.ActiveCardColor
                            } else {
                                com.example.voicejournal.ui.theme.JournalModalDefaults.SoftCardColor
                            },
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (allSelected) 1.5.dp else 1.dp,
                                color = if (allSelected) {
                                    Variables.SchemesPrimary
                                } else {
                                    com.example.voicejournal.ui.theme.JournalModalDefaults.SubtleBorderColor
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (allSelected) "All folders ✓" else "All folders",
                                    fontWeight = if (allSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (allSelected) Variables.SchemesOnPrimaryContainer else Variables.SchemesOnSurface
                                )
                            }
                        }

                        folderOptions.forEach { folder ->
                            val isSelected = selectedFolder == folder
                            Surface(
                                onClick = {
                                    selectedFolder = folder
                                    folderFilterDialogVisible = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    com.example.voicejournal.ui.theme.JournalModalDefaults.ActiveCardColor
                                } else {
                                    com.example.voicejournal.ui.theme.JournalModalDefaults.SoftCardColor
                                },
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) {
                                        Variables.SchemesPrimary
                                    } else {
                                        com.example.voicejournal.ui.theme.JournalModalDefaults.SubtleBorderColor
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isSelected) "$folder ✓" else folder,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) Variables.SchemesOnPrimaryContainer else Variables.SchemesOnSurface
                                    )
                                }
                            }
                        }

                        if (folderOptions.isEmpty()) {
                            Text(
                                text = "No folders available yet.",
                                color = Variables.SchemesOnSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                },
                confirmButton = {
                    androidx.compose.material3.Button(
                        onClick = { folderFilterDialogVisible = false },
                        shape = RoundedCornerShape(12.dp),
                        colors = com.example.voicejournal.ui.theme.JournalModalDefaults.primaryButtonColors()
                    ) {
                        Text("Close")
                    }
                }
            )
        }

        if (settingsDialogVisible) {
            JorieSettingsDialog(
                bibleFeatureEnabled = biblePrefs.bibleFeatureEnabled,
                bibleReferenceLinksEnabled = biblePrefs.bibleReferenceLinksEnabled,
                onToggleBibleFeature = { enabled ->
                    scope.launch { biblePrefsRepo.setBibleFeatureEnabled(enabled) }
                },
                onToggleBibleLinks = { enabled ->
                    scope.launch { biblePrefsRepo.setBibleReferenceLinksEnabled(enabled) }
                },
                onDismiss = { settingsDialogVisible = false }
            )
        }
    }

}
@Composable
fun NoteListScreen(
    navController: NavController,
    notes: List<VoiceJournal>,
    allNotes: List<VoiceJournal> = notes,
    isLoading: Boolean = false,
    selectedFolder: String? = null,
    onClearFolder: (() -> Unit)? = null,
    onCreateNote: (() -> Unit)? = null,
) {
    NoteList(
        journals = notes,
        navController = navController,
        allNotes = allNotes,
        isLoading = isLoading,
        selectedFolder = selectedFolder,
        onClearFolder = onClearFolder,
        onCreateNote = onCreateNote,
    )
}

@Composable
fun JournalTopAppBar(
    navController: NavController,
    selectedFolder: String?,
    onFolderFilterClick: () -> Unit,
    onSettingsClick: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Variables.SchemesPrimary)
            .statusBarsPadding()
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Jorie",
                    style = TextStyle(
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                        color = Variables.SchemesOnPrimary,
                    )
                )
            },
            actions = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { navController.navigate("search") }) {
                        Icon(
                            tint = Variables.SchemesOnPrimary,
                            painter = painterResource(id = R.drawable.search_bar),
                            contentDescription = "Search Icon"
                        )
                    }
                    IconButton(
                        onClick = onSettingsClick,
                        modifier = Modifier.testTag("main_settings_button")
                    ) {
                        Icon(
                            tint = Variables.SchemesOnPrimary,
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings"
                        )
                    }
                    IconButton(onClick = onFolderFilterClick) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                tint = Variables.SchemesOnPrimary,
                                painter = painterResource(id = R.drawable.menu_vertical),
                                contentDescription = "Folder Filter"
                            )
                            if (!selectedFolder.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Variables.SchemesPrimaryContainer)
                                )
                            }
                        }
                    }
                }
            },
            backgroundColor = Variables.SchemesPrimary,
            contentColor = Variables.SchemesOnPrimary,
            elevation = 0.dp
        )
    }
}

@Composable
fun JorieSettingsDialog(
    bibleFeatureEnabled: Boolean,
    bibleReferenceLinksEnabled: Boolean,
    onToggleBibleFeature: (Boolean) -> Unit,
    onToggleBibleLinks: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = JournalModalDefaults.DialogShape,
        containerColor = JournalModalDefaults.ContainerColor,
        titleContentColor = JournalModalDefaults.TitleColor,
        textContentColor = JournalModalDefaults.TextColor,
        icon = {
            JournalDialogIconBadge(imageVector = Icons.Default.Settings)
        },
        title = {
            Text(
                text = "Journal Preferences",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Variables.SchemesOnPrimaryContainer
                )
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("jorie_settings_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Optional Companions",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = Variables.SchemesPrimary
                    )
                )

                SettingsToggleCard(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    title = "Offline Bible Companion",
                    subtitle = "Add the Bible tab with offline WEB & KJV translations.",
                    checked = bibleFeatureEnabled,
                    enabled = true,
                    onCheckedChange = onToggleBibleFeature,
                    switchTestTag = "settings_bible_tab_switch"
                )

                SettingsToggleCard(
                    icon = Icons.Default.Link,
                    title = "Auto-link Scripture in Notes",
                    subtitle = if (bibleFeatureEnabled) {
                        "Underline & open references like John 3:16 while writing."
                    } else {
                        "Enable Offline Bible Companion above to auto-link references."
                    },
                    checked = bibleFeatureEnabled && bibleReferenceLinksEnabled,
                    enabled = bibleFeatureEnabled,
                    onCheckedChange = onToggleBibleLinks,
                    switchTestTag = "settings_bible_links_switch"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = JournalModalDefaults.primaryButtonColors(),
                modifier = Modifier.testTag("settings_done_button")
            ) {
                Text("Done")
            }
        }
    )
}

@Composable
private fun SettingsToggleCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (checked && enabled) JournalModalDefaults.ActiveCardColor else JournalModalDefaults.SoftCardColor,
        border = BorderStroke(
            width = if (checked && enabled) 1.25.dp else 1.dp,
            color = if (checked && enabled) Variables.SchemesPrimary else JournalModalDefaults.SubtleBorderColor
        ),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.6f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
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
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Variables.SchemesOnSurfaceVariant
                    )
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Variables.SchemesOnPrimary,
                    checkedTrackColor = Variables.SchemesPrimary,
                    uncheckedThumbColor = Variables.SchemesOnSurfaceVariant,
                    uncheckedTrackColor = Variables.SchemesSurface
                ),
                modifier = Modifier.testTag(switchTestTag)
            )
        }
    }
}

/*@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalItem(
    modifier: Modifier = Modifier,
    voiceJournal: VoiceJournal
) {

    Column {
        ListItem(
            colors = ListItemDefaults.colors(
                containerColor = Variables.SchemesSurface
            ),
            headlineText = {
                Text(
                    text = voiceJournal.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },

            supportingText = {
                voiceJournal.content?.let {
                    Text(
                        text = it,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            trailingContent = {
                val simpleDate = SimpleDateFormat("d/MMM/yy", Locale.getDefault())
                val journalDate = simpleDate.format(voiceJournal.created)
                Column() {
                    Text(text = journalDate)
                    if (voiceJournal.fileName != "") Icon(
                        painter = painterResource(id = R.drawable.audio_file),
                        contentDescription = ""
                    )
                }

            },
            leadingContent = {

                Row(
                    modifier = Modifier.clip(CircleShape)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .background(color = Color(voiceJournal.color))
                            .size(40.dp)
                            .clip(CircleShape)
                            .border(
                                width = 3.dp,
                                color = Color.Transparent,
                                shape = CircleShape
                            )
                    ) {
                        Text(
                            text = voiceJournal.title.getOrNull(0).toString()
                                .toUpperCase(Locale.getDefault())
                        )
                    }
                }
            },

            modifier = modifier
        )
        Divider()

    }


}*/
