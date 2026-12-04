package com.toby1907.jorie.ui.main.mainScreen

import com.toby1907.jorie.Data.model.VoiceJournal

data class NotesState(
    val notes: List<VoiceJournal> = emptyList(),
    val noteIndex: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null
)