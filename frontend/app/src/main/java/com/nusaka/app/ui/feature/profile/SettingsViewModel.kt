package com.nusaka.app.ui.feature.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.domain.AuthException
import com.nusaka.app.domain.AuthField
import com.nusaka.app.domain.AuthRules
import com.nusaka.app.domain.model.DailyGoal
import com.nusaka.app.domain.model.Language
import com.nusaka.app.domain.model.LearningPreferences
import com.nusaka.app.domain.model.PasswordResetChallenge
import com.nusaka.app.domain.model.User
import com.nusaka.app.domain.repository.AuthRepository
import com.nusaka.app.domain.repository.LearningRepository
import com.nusaka.app.domain.repository.PreferencesRepository
import com.nusaka.app.domain.repository.ReminderScheduler
import com.nusaka.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val users: UserRepository,
    private val prefs: PreferencesRepository,
    private val learning: LearningRepository,
    private val auth: AuthRepository,
    private val reminders: ReminderScheduler,
) : ViewModel() {
    var user by mutableStateOf<User?>(null); private set
    var languages by mutableStateOf<List<Language>>(emptyList()); private set
    var loadError by mutableStateOf<String?>(null); private set

    val preferences = prefs.preferences.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LearningPreferences())

    var saving by mutableStateOf(false); private set
    var nicknameError by mutableStateOf<String?>(null); private set
    var usernameError by mutableStateOf<String?>(null); private set
    var formError by mutableStateOf<String?>(null); private set
    var notice by mutableStateOf<String?>(null)

    var sendingOtp by mutableStateOf(false); private set

    init { load() }

    fun load() = viewModelScope.launch {
        loadError = null
        users.getProfile().fold({ user = it }, { loadError = it.message })
        learning.getLanguages().onSuccess { languages = it }
    }

    fun clearProfileErrors() { nicknameError = null; usernameError = null; formError = null }

    fun saveProfile(nickname: String, username: String, onDone: () -> Unit) {
        val u = user ?: return
        val nick = nickname.trim()
        val name = username.trim().lowercase()
        nicknameError = when {
            nick.isEmpty() -> "Isi nama panggilan"
            nick.length > 50 -> "Maksimal 50 karakter"
            else -> null
        }
        usernameError = AuthRules.usernameError(name)
        formError = null
        if (nicknameError != null || usernameError != null) return
        val newNick = nick.takeIf { it != u.nickname }
        val newName = name.takeIf { it != u.username }
        if (newNick == null && newName == null) { onDone(); return }

        saving = true
        viewModelScope.launch {
            users.updateProfile(username = newName, nickname = newNick).fold(
                onSuccess = { user = it; notice = "Profil disimpan"; onDone() },
                onFailure = { e ->
                    when ((e as? AuthException)?.field) {
                        AuthField.USERNAME -> usernameError = e.message
                        else -> formError = e.message
                    }
                },
            )
            saving = false
        }
    }

    fun sendPasswordOtp(onSent: (String, PasswordResetChallenge) -> Unit) {
        val email = user?.email ?: return
        formError = null
        sendingOtp = true
        viewModelScope.launch {
            auth.forgotPassword(email).fold(
                onSuccess = { challenge -> onSent(email, challenge) },
                onFailure = { formError = it.message },
            )
            sendingOtp = false
        }
    }

    private fun update(change: (LearningPreferences) -> LearningPreferences) = viewModelScope.launch {
        prefs.save(change(prefs.current()))
    }

    fun setLanguage(code: String) { update { it.copy(languageCode = code) }; notice = "Bahasa diganti" }

    fun setGoal(goal: DailyGoal) { update { it.copy(dailyGoal = goal) }; notice = "Target harian disimpan" }

    fun setReminder(enabled: Boolean, hour: Int? = null, minute: Int? = null) = viewModelScope.launch {
        val p = prefs.current().let { it.copy(reminderEnabled = enabled, reminderHour = hour ?: it.reminderHour, reminderMinute = minute ?: it.reminderMinute) }
        prefs.save(p)
        if (enabled) reminders.enable(p.reminderHour, p.reminderMinute) else reminders.disable()
        notice = if (enabled) "Pengingat jam %02d.%02d".format(p.reminderHour, p.reminderMinute) else "Pengingat dimatikan"
    }

    fun logout() = viewModelScope.launch { auth.logout() }
}
