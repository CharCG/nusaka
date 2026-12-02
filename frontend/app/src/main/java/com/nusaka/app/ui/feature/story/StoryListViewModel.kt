package com.nusaka.app.ui.feature.story

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.domain.model.Language
import com.nusaka.app.domain.model.LearningPreferences
import com.nusaka.app.domain.model.NoConnectionException
import com.nusaka.app.domain.model.Story
import com.nusaka.app.domain.model.UserStats
import com.nusaka.app.domain.repository.LearningRepository
import com.nusaka.app.domain.repository.PreferencesRepository
import com.nusaka.app.domain.repository.StoryRepository
import com.nusaka.app.domain.repository.UserRepository
import com.nusaka.app.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StoryListViewModel @Inject constructor(
    private val repo: StoryRepository,
    private val users: UserRepository,
    private val learning: LearningRepository,
    private val prefs: PreferencesRepository,
) : ViewModel() {
    var stats by mutableStateOf<UserStats?>(null); private set
    var languages by mutableStateOf<List<Language>>(emptyList()); private set
    var languageCode by mutableStateOf(LearningPreferences.DEFAULT_LANGUAGE); private set

    private fun loadTopBar() = viewModelScope.launch {
        languageCode = prefs.current().languageCode ?: LearningPreferences.DEFAULT_LANGUAGE
        users.getProfile().onSuccess { stats = it.stats }
        if (languages.isEmpty()) learning.getLanguages().onSuccess { languages = it }
    }

    fun switchLanguage(code: String) = viewModelScope.launch {
        prefs.save(prefs.current().copy(languageCode = code)); languageCode = code
    }

    var state by mutableStateOf<UiState<List<Story>>>(UiState.Loading); private set
    var offline by mutableStateOf(false); private set
    var filter by mutableStateOf<String?>(null)

    var previewId by mutableStateOf<String?>(null); private set
    var unlocking by mutableStateOf(false); private set
    var sheetError by mutableStateOf<String?>(null); private set
    var downloading by mutableStateOf<String?>(null); private set
    var confirmRemove by mutableStateOf<Story?>(null); private set

    val downloadCount = repo.downloads.map { it.size }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val preview: Story? get() = (state as? UiState.Success)?.data?.firstOrNull { it.id == previewId }

    fun load() = viewModelScope.launch {
        loadTopBar()
        if (state !is UiState.Success) state = UiState.Loading
        val result = repo.getStories()
        offline = result.exceptionOrNull() is NoConnectionException
        if (result.isSuccess || state !is UiState.Success) state = result.fold(
            { UiState.Success(it) },
            { UiState.Error(it.message ?: "Terjadi kesalahan") },
        )
    }

    fun openPreview(story: Story) { previewId = story.id; sheetError = null }
    fun closePreview() { previewId = null; sheetError = null }

    fun unlock(story: Story) = viewModelScope.launch {
        unlocking = true; sheetError = null
        repo.unlockStory(story.id).fold(
            onSuccess = { load().join() },
            onFailure = { sheetError = it.toSheetMessage() },
        )
        unlocking = false
    }

    fun download(story: Story) = viewModelScope.launch {
        downloading = story.id; sheetError = null
        repo.download(story.id).onFailure { sheetError = it.toSheetMessage() }
        downloading = null
        load()
    }

    fun askRemove(story: Story?) { confirmRemove = story }

    fun remove(story: Story) = viewModelScope.launch {
        confirmRemove = null
        repo.removeDownload(story.id); load()
    }

    private fun Throwable.toSheetMessage() =
        if (this is NoConnectionException) "Sambungkan internet dulu, ya." else message ?: "Terjadi kesalahan"
}
