package com.nusaka.app.ui.feature.story

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.domain.model.DownloadedStory
import com.nusaka.app.domain.repository.ConnectivityMonitor
import com.nusaka.app.domain.repository.StoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StoryDownloadsViewModel @Inject constructor(
    private val repo: StoryRepository,
    network: ConnectivityMonitor,
) : ViewModel() {
    val downloads = repo.downloads.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val online = network.isOnline.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    var confirmRemove by mutableStateOf<DownloadedStory?>(null); private set

    fun askRemove(story: DownloadedStory?) { confirmRemove = story }
    fun remove(story: DownloadedStory) = viewModelScope.launch { confirmRemove = null; repo.removeDownload(story.id) }
}
