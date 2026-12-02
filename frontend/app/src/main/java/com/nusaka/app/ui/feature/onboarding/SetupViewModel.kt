package com.nusaka.app.ui.feature.onboarding

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.domain.model.DailyGoal
import com.nusaka.app.domain.model.Language
import com.nusaka.app.domain.model.LearningPreferences
import com.nusaka.app.domain.repository.LearningRepository
import com.nusaka.app.domain.repository.PreferencesRepository
import com.nusaka.app.domain.repository.ReminderScheduler
import com.nusaka.app.ui.common.UiState
import com.nusaka.app.ui.common.toUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SetupViewModel @Inject constructor(
    private val learning: LearningRepository,
    private val prefs: PreferencesRepository,
    private val reminders: ReminderScheduler,
) : ViewModel() {
    var step by mutableIntStateOf(0); private set
    var languages by mutableStateOf<UiState<List<Language>>>(UiState.Loading); private set
    var language by mutableStateOf<Language?>(null); private set
    var goal by mutableStateOf(DailyGoal.REGULAR); private set
    var saving by mutableStateOf(false); private set

    init { loadLanguages() }

    fun loadLanguages() = viewModelScope.launch {
        languages = UiState.Loading
        languages = learning.getLanguages().toUiState()
    }

    fun pickLanguage(l: Language) { language = l }
    fun pickGoal(g: DailyGoal) { goal = g }

    val canContinue: Boolean
        get() = when (step) {
            0 -> language != null
            else -> true
        }

    fun next() { if (canContinue && step < STEPS - 1) step++ }

    fun back(): Boolean = if (step > 0) { step--; true } else false

    fun finish(reminderOn: Boolean, onDone: () -> Unit) {
        if (saving) return
        saving = true
        viewModelScope.launch {
            val p = LearningPreferences(
                languageCode = language?.code,
                dailyGoal = goal,
                reminderEnabled = reminderOn,
            )
            prefs.save(p)
            if (reminderOn) reminders.enable(p.reminderHour, p.reminderMinute) else reminders.disable()
            prefs.completeOnboarding()
            onDone()
        }
    }
}
