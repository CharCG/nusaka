package com.nusaka.app.feature.learning

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.core.model.Language
import com.nusaka.app.feature.profile.User
import com.nusaka.app.feature.learning.LearningRepository
import com.nusaka.app.core.storage.PreferencesRepository
import com.nusaka.app.feature.profile.UserRepository
import com.nusaka.app.core.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeData(
    val user: User,
    val languageCode: String,
    val languageName: String,
    val items: List<PathItem>,
    val units: List<UnitInfo>,
) {
    val currentIndex = items.indexOfFirst { it is PathItem.Lesson && it.state == NodeState.Current }
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val users: UserRepository,
    private val learning: LearningRepository,
    private val prefs: PreferencesRepository,
) : ViewModel() {
    var state by mutableStateOf<UiState<HomeData>>(UiState.Loading); private set
    var languages by mutableStateOf<List<Language>>(emptyList()); private set

    init {
        viewModelScope.launch {
            users.user.filterNotNull().collect { u ->
                (state as? UiState.Success)?.let { state = UiState.Success(it.data.copy(user = u)) }
            }
        }
    }

    fun load() = viewModelScope.launch {
        if (state !is UiState.Success) state = UiState.Loading
        state = coroutineScope {
            val active = learning.resolveActiveLanguage()
            learning.getLanguages().onSuccess { languages = it }
            val code = active.getOrNull()?.code
                ?: return@coroutineScope UiState.Error(active.exceptionOrNull()?.message ?: "Daftar bahasa belum tersedia")

            val user = async { users.getProfile() }
            val path = async { learning.getPath(code) }
            runCatching {
                val p = path.await().getOrThrow()
                val items = buildPath(p)
                HomeData(
                    user = user.await().getOrThrow(),
                    languageCode = p.languageCode.ifBlank { code },
                    languageName = p.languageName,
                    items = items,
                    units = items.map { it.unit }.distinctBy { it.order },
                )
            }.fold({ UiState.Success(it) }, { UiState.Error(it.message ?: "Terjadi kesalahan") })
        }
    }

    fun switchLanguage(code: String) = viewModelScope.launch {
        prefs.save(prefs.current().copy(languageCode = code))
        state = UiState.Loading
        load()
    }
}
