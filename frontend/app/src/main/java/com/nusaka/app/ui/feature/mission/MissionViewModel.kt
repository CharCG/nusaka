package com.nusaka.app.ui.feature.mission

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.domain.model.DailyRewardClaim
import com.nusaka.app.domain.model.Quest
import com.nusaka.app.domain.repository.QuestRepository
import com.nusaka.app.domain.repository.RewardRepository
import com.nusaka.app.ui.common.UiState
import com.nusaka.app.ui.common.toUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

@HiltViewModel
class MissionViewModel @Inject constructor(
    private val quests: QuestRepository,
    private val rewards: RewardRepository,
) : ViewModel() {
    var state by mutableStateOf<UiState<List<Quest>>>(UiState.Loading); private set
    var claiming by mutableStateOf<String?>(null); private set
    var message by mutableStateOf<String?>(null); private set
    var messageIsError by mutableStateOf(false); private set
    var dailyAvailable by mutableStateOf(false); private set
    var dailyDialogOpen by mutableStateOf(false); private set
    var dailyClaim by mutableStateOf<DailyRewardClaim?>(null); private set
    var dailyNextAt by mutableStateOf<Instant?>(null); private set
    var claimingDaily by mutableStateOf(false); private set

    fun load() = viewModelScope.launch {
        if (state !is UiState.Success) state = UiState.Loading
        coroutineScope {
            val questsDeferred = async { quests.getQuests() }
            val dailyDeferred = async { rewards.getDailyStatus() }
            state = questsDeferred.await().toUiState()
            dailyDeferred.await().getOrNull()?.let { status ->
                dailyAvailable = status.isAvailable
                dailyNextAt = status.nextAvailableAt
            }
        }
    }

    fun claim(quest: Quest) {
        if (claiming != null) return
        claiming = quest.id
        viewModelScope.launch {
            quests.claim(quest.id).fold(
                onSuccess = { messageIsError = false; message = rewardText(quest) },
                onFailure = { messageIsError = true; message = it.message },
            )
            state = quests.getQuests().toUiState()
            claiming = null
        }
    }

    fun dismiss() { message = null; messageIsError = false }

    fun openDailyReward() {
        if (!dailyAvailable || claimingDaily) return
        dailyClaim = null
        dailyDialogOpen = true
    }

    fun claimDaily() {
        if (claimingDaily || dailyClaim != null) return
        claimingDaily = true
        viewModelScope.launch {
            rewards.claimDaily().fold(
                onSuccess = {
                    dailyClaim = it
                    dailyAvailable = false
                },
                onFailure = {
                    dailyDialogOpen = false
                    messageIsError = true
                    message = it.message
                },
            )
            claimingDaily = false
            load()
        }
    }

    fun dismissDaily() {
        dailyDialogOpen = false
        dailyClaim = null
    }

    private fun rewardText(q: Quest): String = buildList {
        if (q.rewardGems > 0) add("${q.rewardGems} permata")
        if (q.rewardXp > 0) add("${q.rewardXp} XP")
        if (q.rewardEnergy > 0) add("${q.rewardEnergy} energi")
    }.let { if (it.isEmpty()) "Hadiah diklaim!" else "Kamu dapat " + it.joinToString(" dan ") + "!" }
}
