package com.nusaka.app.feature.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.core.model.StreakWeek
import com.nusaka.app.core.model.WeekDay
import com.nusaka.app.feature.learning.LearningPath
import com.nusaka.app.feature.learning.LearningRepository
import com.nusaka.app.feature.story.StoryRepository
import com.nusaka.app.core.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filterNotNull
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
) : ViewModel() {
    var state by mutableStateOf<UiState<ProfileData>>(UiState.Loading); private set

    init {
        viewModelScope.launch {
            users.user.filterNotNull().collect { u ->
                (state as? UiState.Success)?.let {
                    state = UiState.Success(it.data.copy(user = u, week = streakWeekFor(u)))
                }
            }
        }
    }

    private fun streakWeekFor(u: User): List<WeekDay> {
        val today = LocalDate.now(ZoneOffset.UTC)
        val lastStreak = u.stats.lastStreakDate ?: today.takeIf { u.stats.currentStreak > 0 }
        return StreakWeek.of(today, u.stats.currentStreak, lastStreak).orEmpty()
    }

    fun load() = viewModelScope.launch {
        if (state !is UiState.Success) state = UiState.Loading
        state = coroutineScope {
            val user = async { users.getProfile() }
            val storyList = async { stories.getStories() }
            val active = learning.resolveActiveLanguage().getOrNull()
            val path = active?.let { learning.getPath(it.code).getOrNull() }
            val resolvedName = path?.languageName?.ifBlank { null }
                ?: active?.name?.ifBlank { null }
                ?: active?.code.orEmpty()

            user.await().fold(
                onSuccess = { u ->
                    UiState.Success(
                        ProfileData(
                            user = u,
                            storiesDone = storyList.await().getOrNull()?.count { it.isCompleted },
                            languageCode = active?.code.orEmpty(),
                            languageName = resolvedName,
                            unit = path?.currentUnit(),
                            week = streakWeekFor(u),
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
