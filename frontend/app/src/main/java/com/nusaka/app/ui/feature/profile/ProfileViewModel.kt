package com.nusaka.app.ui.feature.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.domain.model.LearningPath
import com.nusaka.app.domain.model.User
import com.nusaka.app.domain.repository.LeaderboardRepository
import com.nusaka.app.domain.repository.LearningRepository
import com.nusaka.app.domain.repository.PreferencesRepository
import com.nusaka.app.domain.repository.StoryRepository
import com.nusaka.app.domain.repository.UserRepository
import com.nusaka.app.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UnitProgress(val order: Int, val done: Int, val total: Int) {
    val fraction get() = if (total == 0) 0f else done.toFloat() / total
}

data class ProfileData(
    val user: User,
    val storiesDone: Int?,
    val rank: Int?,
    val languageCode: String,
    val languageName: String,
    val unit: UnitProgress?,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val users: UserRepository,
    private val stories: StoryRepository,
    private val leaderboard: LeaderboardRepository,
    private val learning: LearningRepository,
    private val prefs: PreferencesRepository,
) : ViewModel() {
    var state by mutableStateOf<UiState<ProfileData>>(UiState.Loading); private set

    fun load() = viewModelScope.launch {
        if (state !is UiState.Success) state = UiState.Loading
        state = coroutineScope {
            val p = prefs.current()
            val user = async { users.getProfile() }
            val storyList = async { stories.getStories() }
            val board = async { leaderboard.getMyRank() }
            val pathDeferred = p.languageCode?.let { saved ->
                async { saved to learning.getPath(saved).getOrNull() }
            }

            val (code, fallbackName, path) = if (pathDeferred != null) {
                val (saved, loaded) = pathDeferred.await()
                Triple(saved, null, loaded)
            } else {
                val first = learning.getLanguages().getOrNull()?.firstOrNull()
                val firstCode = first?.code
                Triple(firstCode, first?.name, firstCode?.let { learning.getPath(it).getOrNull() })
            }
            val resolvedName = path?.languageName?.ifBlank { null }
                ?: fallbackName
                ?: code.orEmpty()

            user.await().fold(
                onSuccess = { u ->
                    UiState.Success(
                        ProfileData(
                            user = u,
                            storiesDone = storyList.await().getOrNull()?.count { it.isCompleted },
                            rank = board.await().getOrNull()?.rank,
                            languageCode = code.orEmpty(),
                            languageName = resolvedName,
                            unit = path?.currentUnit(),
                        ),
                    )
                },
                onFailure = { UiState.Error(it.message ?: "Terjadi kesalahan") },
            )
        }
    }

    private fun LearningPath.currentUnit(): UnitProgress? {
        val unit = units.sortedBy { it.order }.let { list ->
            list.firstOrNull { u -> u.chapters.any { c -> c.lessons.any { !it.isCompleted } } } ?: list.lastOrNull()
        } ?: return null
        val lessons = unit.chapters.flatMap { it.lessons }
        return UnitProgress(unit.order, lessons.count { it.isCompleted }, lessons.size)
    }
}
