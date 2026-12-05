package com.nusaka.app.feature.story

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.nusaka.app.core.model.NoConnectionException
import com.nusaka.app.core.system.SpeechPlayer
import com.nusaka.app.core.ui.common.UiState
import com.nusaka.app.feature.profile.UserRepository
import com.nusaka.app.navigation.AppRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface StoryCompletionPhase {
    data object Reading : StoryCompletionPhase
    data object Submitting : StoryCompletionPhase
    data class Done(val completion: StoryCompletion) : StoryCompletionPhase
    data class Error(val message: String) : StoryCompletionPhase
}

@HiltViewModel
class StoryReaderViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: StoryRepository,
    private val speech: SpeechPlayer,
    private val users: UserRepository,
) : ViewModel() {
    private val args = savedStateHandle.toRoute<AppRoute.Story>()
    private val storyId: String = args.storyId
    private val pageArg: Int = args.page
    private val autoFinish: Boolean = args.finish

    var state by mutableStateOf<UiState<StoryContent>>(UiState.Loading); private set
    var startPage by mutableIntStateOf(0); private set
    var textSize by mutableIntStateOf(0); private set

    var completionPhase by mutableStateOf<StoryCompletionPhase>(StoryCompletionPhase.Reading); private set
    var durationMs by mutableLongStateOf(0L); private set
    private var startedAt = 0L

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
                startedAt = System.currentTimeMillis()
                state = UiState.Success(story)
                if (autoFinish && completionPhase is StoryCompletionPhase.Reading) finish()
            },
            onFailure = {
                state = UiState.Error(if (it is NoConnectionException) "Yah, koneksi terputus. Unduh cerita supaya bisa dibaca tanpa internet." else it.message ?: "Terjadi kesalahan")
            },
        )
    }

    fun onPageShown(page: Int) {
        viewModelScope.launch { repo.saveLastReadPage(storyId, page + 1) }
    }

    fun speakWord(word: String, languageCode: String) = speech.speakWord(word, languageCode)

    fun cycleTextSize() { textSize = (textSize + 1) % 3 }

    fun finish() {
        if (completionPhase is StoryCompletionPhase.Submitting || completionPhase is StoryCompletionPhase.Done) return
        speech.stop()
        if (durationMs == 0L && startedAt > 0L) durationMs = System.currentTimeMillis() - startedAt
        completionPhase = StoryCompletionPhase.Submitting
        viewModelScope.launch {
            repo.completeStory(storyId).fold(
                onSuccess = {
                    completionPhase = StoryCompletionPhase.Done(it)
                    launch { users.getProfile() }
                },
                onFailure = {
                    val message = if (it is NoConnectionException) {
                        "Sambungkan internet untuk menyimpan hasil dan hadiahmu."
                    } else {
                        it.message ?: "Gagal menyimpan hasil"
                    }
                    completionPhase = StoryCompletionPhase.Error(message)
                },
            )
        }
    }

    override fun onCleared() { speech.stop() }
}
