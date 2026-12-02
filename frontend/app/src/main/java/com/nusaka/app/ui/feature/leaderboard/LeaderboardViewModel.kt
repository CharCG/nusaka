package com.nusaka.app.ui.feature.leaderboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.domain.model.LeaderboardEntry
import com.nusaka.app.domain.repository.LeaderboardRepository
import com.nusaka.app.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LeaderboardViewModel @Inject constructor(private val repo: LeaderboardRepository) : ViewModel() {
    var state by mutableStateOf<UiState<Unit>>(UiState.Loading); private set
    var entries by mutableStateOf<List<LeaderboardEntry>>(emptyList()); private set
    var me by mutableStateOf<LeaderboardEntry?>(null); private set
    var total by mutableStateOf(0); private set
    var hasNext by mutableStateOf(false); private set
    var loadingMore by mutableStateOf(false); private set
    var moreFailed by mutableStateOf(false); private set
    private var pages = 0

    fun load() = viewModelScope.launch {
        if (state !is UiState.Success) state = UiState.Loading
        val mine = async { repo.getMyRank() }
        val size = (pages.coerceAtLeast(1) * PAGE).coerceAtMost(100)
        repo.getLeaderboard(1, size).fold(
            onSuccess = { p ->
                entries = p.entries; hasNext = p.hasNext; total = p.total
                pages = size / PAGE; moreFailed = false
                state = UiState.Success(Unit)
            },
            onFailure = { if (state !is UiState.Success) state = UiState.Error(it.message ?: "Terjadi kesalahan") },
        )
        mine.await().onSuccess { me = it }
    }

    fun loadMore() {
        if (loadingMore || !hasNext || state !is UiState.Success) return
        viewModelScope.launch {
            loadingMore = true; moreFailed = false
            repo.getLeaderboard(pages + 1, PAGE).fold(
                onSuccess = { p ->
                    pages += 1
                    entries = (entries + p.entries).distinctBy { it.userId }
                    hasNext = p.hasNext; total = p.total
                },
                onFailure = { moreFailed = true },
            )
            loadingMore = false
        }
    }

    private companion object { const val PAGE = 20 }
}
