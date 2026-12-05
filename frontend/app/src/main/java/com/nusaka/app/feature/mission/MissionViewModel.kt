package com.nusaka.app.feature.mission

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.core.ui.common.UiState
import com.nusaka.app.core.ui.common.toUiState
import com.nusaka.app.feature.profile.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MissionViewModel @Inject constructor(
    private val quests: QuestRepository,
    private val rewards: RewardRepository,
    private val users: UserRepository,
) : ViewModel() {
    var state by mutableStateOf<UiState<List<Quest>>>(UiState.Loading); private set
    var claiming by mutableStateOf<String?>(null); private set
    var message by mutableStateOf<String?>(null); private set
    var messageTitle by mutableStateOf("Misi"); private set
    var messageIsError by mutableStateOf(false); private set
    var dailyAvailable by mutableStateOf(false); private set
    var claimingDaily by mutableStateOf(false); private set

    fun load() = viewModelScope.launch {
        if (state !is UiState.Success) state = UiState.Loading
        coroutineScope {
            val questsDeferred = async { quests.getQuests() }
            val dailyDeferred = async { rewards.getDailyStatus() }
            state = questsDeferred.await().toUiState()
            dailyAvailable = dailyDeferred.await().getOrNull()?.isAvailable == true
        }
    }

    fun claim(quest: Quest) {
        if (claiming != null) return
        claiming = quest.id
        viewModelScope.launch {
            quests.claim(quest.id).fold(
                onSuccess = {
                    messageTitle = "Misi"; messageIsError = false; message = rewardText(quest)
                    launch { users.getProfile() }
                },
                onFailure = { messageTitle = "Gagal"; messageIsError = true; message = it.message },
            )
            state = quests.getQuests().toUiState()
            claiming = null
        }
    }

    fun dismiss() { message = null; messageIsError = false }

    fun claimDaily() {
        if (!dailyAvailable || claimingDaily) return
        claimingDaily = true
        viewModelScope.launch {
            rewards.claimDaily().fold(
                onSuccess = { claim ->
                    dailyAvailable = false
                    messageTitle = "Hadiah Harian"
                    messageIsError = false
                    message = dailyRewardText(claim.energy, claim.gems)
                    launch { users.getProfile() }
                },
                onFailure = {
                    messageTitle = "Gagal"
                    messageIsError = true
                    message = it.message
                },
            )
            claimingDaily = false
            load()
        }
    }

    private fun dailyRewardText(energy: Int, gems: Int): String = buildList {
        if (energy > 0) add("$energy energi")
        if (gems > 0) add("$gems permata")
    }.let { if (it.isEmpty()) "Hadiah harian diklaim!" else "Kamu dapat " + it.joinToString(" dan ") + "!" }

    private fun rewardText(q: Quest): String = buildList {
        if (q.rewardGems > 0) add("${q.rewardGems} permata")
        if (q.rewardXp > 0) add("${q.rewardXp} XP")
        if (q.rewardEnergy > 0) add("${q.rewardEnergy} energi")
    }.let { if (it.isEmpty()) "Hadiah diklaim!" else "Kamu dapat " + it.joinToString(" dan ") + "!" }
}
