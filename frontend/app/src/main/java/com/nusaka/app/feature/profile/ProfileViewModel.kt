package com.nusaka.app.feature.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.core.model.StreakWeek
import com.nusaka.app.core.model.WeekDay
import com.nusaka.app.feature.learning.LearningPath
import com.nusaka.app.feature.profile.User
import com.nusaka.app.feature.learning.LearningRepository
import com.nusaka.app.core.storage.PreferencesRepository
import com.nusaka.app.feature.story.StoryRepository
import com.nusaka.app.feature.profile.UserRepository
import com.nusaka.app.core.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneOffset
import javax.inject.Inject

data class UnitProgress(val order: Int, val done: Int, val total: Int) {
    val fraction get() = if (total == 0) 0f else done.toFloat() / total
}

data class ProfileData(
    val user: User,
    val storiesDone: Int?,
    val languageCode: String,
    val languageName: String,
    val unit: UnitProgress?,
    val week: List<WeekDay>,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val users: UserRepository,
    private val stories: StoryRepository,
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
                    val today = LocalDate.now(ZoneOffset.UTC)
                    val lastStreak = u.stats.lastStreakDate ?: today.takeIf { u.stats.currentStreak > 0 }
                    val week = StreakWeek.of(today, u.stats.currentStreak, lastStreak).orEmpty()
                    UiState.Success(
                        ProfileData(
                            user = u,
                            storiesDone = storyList.await().getOrNull()?.count { it.isCompleted },
                            languageCode = code.orEmpty(),
                            languageName = resolvedName,
                            unit = path?.currentUnit(),
                            week = week,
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
