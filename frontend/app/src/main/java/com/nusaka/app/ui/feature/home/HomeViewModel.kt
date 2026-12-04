package com.nusaka.app.ui.feature.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.domain.model.Language
import com.nusaka.app.domain.model.User
import com.nusaka.app.domain.repository.LearningRepository
import com.nusaka.app.domain.repository.PreferencesRepository
import com.nusaka.app.domain.repository.UserRepository
import com.nusaka.app.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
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

    fun load() = viewModelScope.launch {
        if (state !is UiState.Success) state = UiState.Loading
        state = coroutineScope {
            val langsDeferred = async { learning.getLanguages() }
            val savedCode = prefs.current().languageCode
            val langsRes = if (savedCode == null) langsDeferred.await() else null
            val resolvedFromList = langsRes?.getOrNull()
            if (resolvedFromList != null) languages = resolvedFromList
            val code = savedCode ?: resolvedFromList?.firstOrNull()?.code
            if (code == null) {
                return@coroutineScope UiState.Error(langsRes?.exceptionOrNull()?.message ?: "Daftar bahasa belum tersedia")
            }

            val user = async { users.getProfile() }
            val path = async { learning.getPath(code) }
            if (savedCode != null) langsDeferred.await().onSuccess { languages = it }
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
