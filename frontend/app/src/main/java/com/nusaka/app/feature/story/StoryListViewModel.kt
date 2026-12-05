package com.nusaka.app.feature.story

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.core.model.NoConnectionException
import com.nusaka.app.feature.story.Story
import com.nusaka.app.core.model.UserStats
import com.nusaka.app.feature.story.StoryRepository
import com.nusaka.app.feature.profile.UserRepository
import com.nusaka.app.core.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StoryListViewModel @Inject constructor(
    private val repo: StoryRepository,
    private val users: UserRepository,
) : ViewModel() {
    var stats by mutableStateOf(users.user.value?.stats); private set

    init {
        viewModelScope.launch {
            users.user.filterNotNull().collect { stats = it.stats }
        }
    }

    private fun loadTopBar() = viewModelScope.launch {
        users.getProfile()
    }

    var state by mutableStateOf<UiState<List<Story>>>(UiState.Loading); private set
    var offline by mutableStateOf(false); private set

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
