package com.nusaka.app.ui.feature.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.domain.model.DailyRewardClaim
import com.nusaka.app.domain.model.Language
import com.nusaka.app.domain.model.User
import com.nusaka.app.domain.repository.LearningRepository
import com.nusaka.app.domain.repository.PreferencesRepository
import com.nusaka.app.domain.repository.RewardRepository
import com.nusaka.app.domain.repository.UserRepository
import com.nusaka.app.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.time.Instant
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
    private val rewards: RewardRepository,
    private val learning: LearningRepository,
    private val prefs: PreferencesRepository,
) : ViewModel() {
    var state by mutableStateOf<UiState<HomeData>>(UiState.Loading); private set
    var languages by mutableStateOf<List<Language>>(emptyList()); private set

    var rewardMessage by mutableStateOf<String?>(null); private set
    var rewardIsError by mutableStateOf(false); private set
    var dailyOffer by mutableStateOf(false); private set
    var dailyClaim by mutableStateOf<DailyRewardClaim?>(null); private set
    var dailyNextAt by mutableStateOf<Instant?>(null); private set
    var claiming by mutableStateOf(false); private set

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
            val daily = async { rewards.getDailyStatus() }
            if (savedCode != null) langsDeferred.await().onSuccess { languages = it }
            runCatching {
                val p = path.await().getOrThrow()
                val dailyStatus = daily.await().getOrNull()
                dailyNextAt = dailyStatus?.nextAvailableAt
                if (dailyStatus?.isAvailable == true && dailyClaim == null) dailyOffer = true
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

    fun claimDaily() = viewModelScope.launch {
        claiming = true
        rewards.claimDaily().fold(
            onSuccess = { dailyClaim = it },
            onFailure = { dailyOffer = false; rewardIsError = true; rewardMessage = it.message },
        )
        claiming = false
        load()
    }

    fun dismissDaily() { dailyOffer = false; dailyClaim = null; dailyNextAt = null }

    fun dismissReward() { rewardMessage = null }
}
