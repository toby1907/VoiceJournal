package com.example.voicejournal.bible.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.voicejournal.bible.data.BibleTranslation
import java.util.Locale

@Composable
fun BibleLanguagesScreen(
    navController: NavController,
    viewModel: BibleViewModel = hiltViewModel()
) {
    val translations by viewModel.translations.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val storageBytes by viewModel.offlineStorageBytes.collectAsState()

    BibleLanguagesContent(
        translations = translations,
        primaryTranslationId = prefs.primaryTranslationId,
        splitTranslationId = prefs.splitTranslationId,
        offlineStorageBytes = storageBytes,
        onBack = { navController.popBackStack() },
        onOpenBookmarks = { navController.navigate(BibleRoutes.BOOKMARKS) },
        onOpenSearch = { navController.navigate(BibleRoutes.SEARCH) },
        onSelectPrimaryTranslation = { viewModel.setPrimaryTranslation(it) },
        onSelectSplitTranslation = { viewModel.setSplitTranslation(it) }
    )
}

@Composable
fun BibleLanguagesContent(
    translations: List<BibleTranslation>,
    primaryTranslationId: String,
    splitTranslationId: String,
    offlineStorageBytes: Long,
    onBack: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenSearch: () -> Unit,
    onSelectPrimaryTranslation: (String) -> Unit,
    onSelectSplitTranslation: (String) -> Unit
) {
    val effectiveTranslations = remember(translations) {
        if (translations.isNotEmpty()) translations
        else listOf(
            BibleTranslation("WEB", "English (WEB)", "WEB", "English", "World English Bible · Modern Public Domain"),
            BibleTranslation("KJV", "English (KJV)", "KJV", "English", "King James Version · Classic Public Domain")
        )
    }

    val primaryTranslation = effectiveTranslations.firstOrNull { it.id == primaryTranslationId }
        ?: effectiveTranslations.first()
    val splitTranslation = effectiveTranslations.firstOrNull { it.id == splitTranslationId }
        ?: effectiveTranslations.last()

    var showPrimaryDropdown by remember { mutableStateOf(false) }
    var showSplitDropdown by remember { mutableStateOf(false) }
    var showOfflineDialog by remember { mutableStateOf(false) }

    val storageSizeMb = remember(offlineStorageBytes) {
        if (offlineStorageBytes <= 0L) "10.2 MB"
        else String.format(Locale.US, "%.1f MB", offlineStorageBytes / (1024.0 * 1024.0))
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = BibleTheme.Background,
        topBar = {
            BibleTopBarContainer {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("bible_languages_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = BibleTheme.PrimaryUmber
                        )
                    }
                    Text(
                        text = "THE BIBLE",
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.5.sp,
                            color = BibleTheme.PrimaryUmber
                        )
                    )
                    IconButton(onClick = onOpenBookmarks) {
                        Icon(
                            imageVector = Icons.Default.BookmarkBorder,
                            contentDescription = "Bookmarks",
                            tint = BibleTheme.PrimaryUmber
                        )
                    }
                    IconButton(onClick = onOpenSearch) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = BibleTheme.PrimaryUmber
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BibleTheme.Background)
                .padding(innerPadding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Translate,
                    contentDescription = null,
                    tint = BibleTheme.PrimaryUmber,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = "Languages",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = BibleTheme.TextPrimary
                    )
                )
            }

            // System Language section matching LanguagesScreen.png
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "System Language",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = BibleTheme.PrimaryUmber
                    )
                )
                Text(
                    text = "App Interface",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Medium,
                        color = BibleTheme.TextSecondary
                    )
                )
                BiblePeachDropdownField(
                    selectedText = "English (Default)",
                    onClick = {},
                    enabled = false
                )
                Text(
                    text = "Follows your device language setting.",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = BibleTheme.TextSecondary
                    )
                )
            }

            HorizontalDivider(color = BibleTheme.DividerColor)

            // Bible Language section matching LanguagesScreen.png
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Bible Language",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = BibleTheme.PrimaryUmber
                    )
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Main Language",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                            color = BibleTheme.TextSecondary
                        )
                    )
                    Box {
                        BiblePeachDropdownField(
                            selectedText = primaryTranslation.name,
                            onClick = { showPrimaryDropdown = true },
                            modifier = Modifier.testTag("bible_primary_translation_selector")
                        )
                        DropdownMenu(
                            expanded = showPrimaryDropdown,
                            onDismissRequest = { showPrimaryDropdown = false },
                            modifier = Modifier.background(BibleTheme.Background)
                        ) {
                            effectiveTranslations.forEach { item ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(item.name, color = BibleTheme.TextPrimary)
                                            if (item.id == primaryTranslation.id) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = BibleTheme.PrimaryUmber,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        showPrimaryDropdown = false
                                        onSelectPrimaryTranslation(item.id)
                                    }
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Default Split Screen Language",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                            color = BibleTheme.TextSecondary
                        )
                    )
                    Box {
                        BiblePeachDropdownField(
                            selectedText = splitTranslation.name,
                            onClick = { showSplitDropdown = true },
                            modifier = Modifier.testTag("bible_split_translation_selector")
                        )
                        DropdownMenu(
                            expanded = showSplitDropdown,
                            onDismissRequest = { showSplitDropdown = false },
                            modifier = Modifier.background(BibleTheme.Background)
                        ) {
                            effectiveTranslations.forEach { item ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(item.name, color = BibleTheme.TextPrimary)
                                            if (item.id == splitTranslation.id) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = BibleTheme.PrimaryUmber,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        showSplitDropdown = false
                                        onSelectSplitTranslation(item.id)
                                    }
                                )
                            }
                        }
                    }
                    Text(
                        text = "Shown in the lower pane during parallel reading.",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = BibleTheme.TextSecondary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Manage Offline Translations card matching LanguagesScreen.png
            Surface(
                onClick = { showOfflineDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bible_manage_offline_card"),
                shape = RoundedCornerShape(16.dp),
                color = BibleTheme.MutedCream,
                border = BorderStroke(1.dp, BibleTheme.WarmBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BibleTheme.SoftPeach,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                tint = BibleTheme.PrimaryUmber,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Manage Offline Translations",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = BibleTheme.TextPrimary
                            )
                        )
                        Text(
                            text = "${effectiveTranslations.size} translations installed · $storageSizeMb",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = BibleTheme.TextSecondary
                            )
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = BibleTheme.PrimaryUmber
                    )
                }
            }
        }
    }

    if (showOfflineDialog) {
        AlertDialog(
            onDismissRequest = { showOfflineDialog = false },
            containerColor = BibleTheme.Background,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Installed Offline Translations",
                    fontWeight = FontWeight.Bold,
                    color = BibleTheme.TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    effectiveTranslations.forEach { t ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = BibleTheme.MutedCream,
                            border = BorderStroke(1.dp, BibleTheme.WarmBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = t.name,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BibleTheme.TextPrimary
                                )
                                Text(
                                    text = t.description,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = BibleTheme.TextSecondary
                                    )
                                )
                            }
                        }
                    }
                    Text(
                        text = "Total offline storage: $storageSizeMb (all 66 books available without internet).",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = BibleTheme.TextSecondary
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showOfflineDialog = false },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BibleTheme.PrimaryUmber,
                        contentColor = Color.White
                    )
                ) {
                    Text("Done")
                }
            }
        )
    }
}

@Composable
private fun BiblePeachDropdownField(
    selectedText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = BibleTheme.SoftPeach,
        border = BorderStroke(1.dp, BibleTheme.WarmBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = selectedText,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium,
                    color = BibleTheme.TextPrimary
                )
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = BibleTheme.PrimaryUmber
            )
        }
    }
}
