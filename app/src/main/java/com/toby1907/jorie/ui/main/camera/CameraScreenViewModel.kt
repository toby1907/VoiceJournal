package com.toby1907.jorie.ui.main.camera

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toby1907.jorie.Data.SettingsRepository
import com.toby1907.jorie.Data.VoiceJournalRepositoryImpl
import com.toby1907.jorie.core.media.JournalMediaStorage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class CameraScreenViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val voiceJournalRepository: VoiceJournalRepositoryImpl,
    private val context: Context,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    var currentNoteId: Int? = null

    private val _bitmaps = MutableStateFlow<List<Bitmap>>(emptyList())
    val bitmaps = _bitmaps.asStateFlow()

    init {
        savedStateHandle.get<Int>("noteId")?.let { noteId ->
            if (noteId != -1) {
                currentNoteId = noteId
            }
        }
    }

    fun onTakePhoto(bitmap: Bitmap) {
        _bitmaps.value += bitmap
    }

    fun saveCapturedImage(bitmap: Bitmap) {
        viewModelScope.launch {
            val savedUri = withContext(Dispatchers.IO) {
                JournalMediaStorage.saveCapturedBitmap(context, bitmap)
            }
            if (savedUri != null) {
                settingsRepository.saveSelectedUris(listOf(savedUri))
                Log.d("Camera ViewModel", "savedImage: $savedUri")
            }
        }
    }
}