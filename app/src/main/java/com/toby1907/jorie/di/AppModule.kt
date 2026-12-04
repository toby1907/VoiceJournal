package com.toby1907.jorie.di

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import com.toby1907.jorie.Data.SettingsRepository
import com.toby1907.jorie.Data.VoiceJournalDatabase
import com.toby1907.jorie.Data.VoiceJournalRepositoryImpl
import com.toby1907.jorie.bible.data.BibleOfflineDatabaseHelper
import com.toby1907.jorie.bible.data.BiblePreferencesRepository
import com.toby1907.jorie.bible.data.BibleRepository
import com.toby1907.jorie.bible.data.BibleUserDatabase
import com.toby1907.jorie.core.AudioPlayer
import com.toby1907.jorie.core.AudioPlayerImpl
import com.toby1907.jorie.core.AudioRecorder
import com.toby1907.jorie.core.AudioRecorderImpl
import com.toby1907.jorie.dataStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
class AppModule {

    @Singleton
    @Provides
    fun provideContext(application: Application): Context = application.applicationContext

    @Provides
    @Singleton
    fun provideNoteDatabase(app: Application): VoiceJournalDatabase {
        return Room.databaseBuilder(app.applicationContext, VoiceJournalDatabase::class.java, "voice.db")
            .build()
    }

    @Provides
    @Singleton
    fun provideNoteRepository(db: VoiceJournalDatabase): VoiceJournalRepositoryImpl {
        return VoiceJournalRepositoryImpl(db.voiceJournalDao())
    }

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> {
        return context.dataStore
    }

    @Provides
    @Singleton
    fun provideSettingsRepository(dataStore: DataStore<Preferences>): SettingsRepository {
        return SettingsRepository(dataStore)
    }

    @Provides
    @Singleton
    fun provideAudioRecorder(): AudioRecorder {
        return AudioRecorderImpl()
    }

    @Provides
    @Singleton
    fun provideAudioPlayer(): AudioPlayer {
        return AudioPlayerImpl()
    }

    @Provides
    @Singleton
    fun provideBibleOfflineDatabaseHelper(@ApplicationContext context: Context): BibleOfflineDatabaseHelper {
        return BibleOfflineDatabaseHelper(context)
    }

    @Provides
    @Singleton
    fun provideBibleUserDatabase(@ApplicationContext context: Context): BibleUserDatabase {
        return BibleUserDatabase.getInstance(context)
    }

    @Provides
    @Singleton
    fun provideBiblePreferencesRepository(@ApplicationContext context: Context): BiblePreferencesRepository {
        return BiblePreferencesRepository(context)
    }

    @Provides
    @Singleton
    fun provideBibleRepository(
        offlineDb: BibleOfflineDatabaseHelper,
        userDb: BibleUserDatabase,
        prefsRepo: BiblePreferencesRepository
    ): BibleRepository {
        return BibleRepository(offlineDb, userDb.bibleUserDao(), prefsRepo)
    }
}