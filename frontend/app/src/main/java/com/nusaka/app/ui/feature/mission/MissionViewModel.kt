package com.nusaka.app.ui.feature.mission

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.domain.model.Quest
import com.nusaka.app.domain.repository.QuestRepository
import com.nusaka.app.ui.common.UiState
import com.nusaka.app.ui.common.toUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MissionViewModel @Inject constructor(private val quests: QuestRepository) : ViewModel() {
    var state by mutableStateOf<UiState<List<Quest>>>(UiState.Loading); private set
    var claiming by mutableStateOf<String?>(null); private set
    var message by mutableStateOf<String?>(null); private set
    var messageIsError by mutableStateOf(false); private set

    fun load() = viewModelScope.launch {
        if (state !is UiState.Success) state = UiState.Loading
        state = quests.getQuests().toUiState()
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

    private fun rewardText(q: Quest): String = buildList {
        if (q.rewardGems > 0) add("${q.rewardGems} permata")
        if (q.rewardXp > 0) add("${q.rewardXp} XP")
        if (q.rewardEnergy > 0) add("${q.rewardEnergy} energi")
    }.let { if (it.isEmpty()) "Hadiah diklaim!" else "Kamu dapat " + it.joinToString(" dan ") + "!" }
}
