package com.toby1907.jorie.ui.main.mainScreen

import com.toby1907.jorie.Data.model.VoiceJournal

sealed class NotesEvent {
data class DeleteNote(val voiceJournal: VoiceJournal): NotesEvent()
    //object RestoreNote: NoteEvent()


}