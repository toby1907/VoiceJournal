package com.example.voicejournal.bible.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.biblePrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "bible_preferences")

class BiblePreferencesRepository(private val dataStore: DataStore<Preferences>) {

    constructor(context: Context) : this(context.biblePrefsDataStore)

    private object Keys {
        val PRIMARY_TRANSLATION = stringPreferencesKey("primary_translation")
        val SPLIT_TRANSLATION = stringPreferencesKey("split_translation")
        val LAST_BOOK_ID = intPreferencesKey("last_book_id")
        val LAST_CHAPTER = intPreferencesKey("last_chapter")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val BIBLE_FEATURE_ENABLED = booleanPreferencesKey("bible_feature_enabled")
        val BIBLE_LINKS_ENABLED = booleanPreferencesKey("bible_links_enabled")
        val HAS_COMPLETED_PERSONALIZATION = booleanPreferencesKey("has_completed_personalization")
    }

    val preferences: Flow<BibleUserPreferences> = dataStore.data.map { prefs ->
        val bibleEnabled = prefs[Keys.BIBLE_FEATURE_ENABLED] ?: false
        BibleUserPreferences(
            primaryTranslationId = prefs[Keys.PRIMARY_TRANSLATION] ?: "WEB",
            splitTranslationId = prefs[Keys.SPLIT_TRANSLATION] ?: "KJV",
            lastBookId = prefs[Keys.LAST_BOOK_ID] ?: 40,
            lastChapter = prefs[Keys.LAST_CHAPTER] ?: 1,
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.45f),
            bibleFeatureEnabled = bibleEnabled,
            bibleReferenceLinksEnabled = if (bibleEnabled) {
                prefs[Keys.BIBLE_LINKS_ENABLED] ?: true
            } else {
                false
            },
            hasCompletedPersonalization = prefs[Keys.HAS_COMPLETED_PERSONALIZATION] ?: false
        )
    }

    suspend fun setPrimaryTranslation(translationId: String) {
        dataStore.edit { it[Keys.PRIMARY_TRANSLATION] = translationId }
    }

    suspend fun setSplitTranslation(translationId: String) {
        dataStore.edit { it[Keys.SPLIT_TRANSLATION] = translationId }
    }

    suspend fun setLastRead(bookId: Int, chapter: Int) {
        dataStore.edit {
            it[Keys.LAST_BOOK_ID] = bookId
            it[Keys.LAST_CHAPTER] = chapter
        }
    }

    suspend fun setFontScale(scale: Float) {
        dataStore.edit {
            it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.45f)
        }
    }

    suspend fun setBibleFeatureEnabled(enabled: Boolean) {
        dataStore.edit {
            it[Keys.BIBLE_FEATURE_ENABLED] = enabled
            it[Keys.BIBLE_LINKS_ENABLED] = enabled
        }
    }

    suspend fun setBibleReferenceLinksEnabled(enabled: Boolean) {
        dataStore.edit {
            it[Keys.BIBLE_LINKS_ENABLED] = enabled
        }
    }

    suspend fun completePersonalization(enableBible: Boolean) {
        dataStore.edit {
            it[Keys.HAS_COMPLETED_PERSONALIZATION] = true
            it[Keys.BIBLE_FEATURE_ENABLED] = enableBible
            it[Keys.BIBLE_LINKS_ENABLED] = enableBible
        }
    }
}
