package com.nusaka.app.ui.feature.story

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.domain.model.NoConnectionException
import com.nusaka.app.domain.model.StoryCompletion
import com.nusaka.app.domain.model.StoryContent
import com.nusaka.app.domain.repository.StoryNarrator
import com.nusaka.app.domain.repository.StoryRepository
import com.nusaka.app.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StoryReaderViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: StoryRepository,
    private val narrator: StoryNarrator,
) : ViewModel() {
    private val storyId: String = checkNotNull(savedStateHandle["storyId"])
    private val pageArg: Int = savedStateHandle["page"] ?: -1

    var state by mutableStateOf<UiState<StoryContent>>(UiState.Loading); private set
    var startPage by mutableIntStateOf(0); private set
    var textSize by mutableIntStateOf(0); private set

    var finished by mutableStateOf(savedStateHandle["finish"] ?: false); private set
    var claiming by mutableStateOf(false); private set
    var claimed by mutableStateOf<StoryCompletion?>(null); private set
    var claimError by mutableStateOf<String?>(null); private set

    init { load() }

    fun load() = viewModelScope.launch {
        state = UiState.Loading
        val last = repo.getLastReadPage(storyId)
        repo.getStoryPages(storyId).fold(
            onSuccess = { story ->
                if (story.pages.isEmpty()) {
                    state = UiState.Error("Cerita ini belum punya halaman")
                    return@fold
                }
                startPage = (if (pageArg >= 0) pageArg else (last ?: 1) - 1).coerceIn(0, story.pages.lastIndex)
                state = UiState.Success(story)
            },
            onFailure = {
                state = UiState.Error(if (it is NoConnectionException) "Yah, koneksi terputus. Unduh cerita supaya bisa dibaca tanpa internet." else it.message ?: "Terjadi kesalahan")
            },
        )
    }

    fun onPageShown(page: Int) {
        viewModelScope.launch { repo.saveLastReadPage(storyId, page + 1) }
    }

    fun speakWord(word: String, languageCode: String) = narrator.speakWord(word, languageCode)

    fun cycleTextSize() { textSize = (textSize + 1) % 3 }

    fun finish() { narrator.stop(); finished = true }

    fun claim() = viewModelScope.launch {
        claiming = true; claimError = null
        repo.completeStory(storyId).fold(
            onSuccess = { claimed = it },
            onFailure = {
                claimError = if (it is NoConnectionException) "Sambungkan internet untuk mengklaim hadiahmu." else it.message
            },
        )
        claiming = false
    }

    override fun onCleared() { narrator.stop() }
}
