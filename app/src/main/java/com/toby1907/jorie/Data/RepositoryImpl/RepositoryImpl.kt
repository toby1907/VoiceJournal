package com.toby1907.jorie.Data.RepositoryImpl

import com.toby1907.jorie.Data.model.VoiceJournal
import kotlinx.coroutines.flow.Flow

interface VoiceJournalRepository {
    fun getNote(id: Int): Flow<VoiceJournal?>
    fun delete(voiceJournal: VoiceJournal)
    suspend  fun save(voiceJournal: VoiceJournal)
    suspend fun update(voiceJournal: VoiceJournal)
    fun getAllVoiceJournals() : Flow<List<VoiceJournal>>
    fun searchDatabase(searchQuery: String): Flow<List<VoiceJournal>>
   // suspend  fun save(voiceJournal: VoiceJournal,callback: (Int) -> Unit)
    suspend fun saveAndId(voiceJournal: VoiceJournal): Long
}
