package com.nusaka.app.core.storage

import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

enum class DailyGoal(val minutes: Int, val title: String) {
    CASUAL(5, "Santai"),
    REGULAR(10, "Biasa"),
    SERIOUS(15, "Serius"),
    INTENSE(20, "Intens");

    companion object {
        fun fromMinutes(minutes: Int?) = entries.firstOrNull { it.minutes == minutes }
    }
}

data class LearningPreferences(
    val languageCode: String? = null,
    val dailyGoal: DailyGoal? = null,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = DEFAULT_REMINDER_HOUR,
    val reminderMinute: Int = 0,
) {
    companion object {
        const val DEFAULT_REMINDER_HOUR = 19
    }
}

interface PreferencesRepository {
    val preferences: Flow<LearningPreferences>
    suspend fun current(): LearningPreferences
    suspend fun save(prefs: LearningPreferences)
    val onboardingDone: Flow<Boolean>
    suspend fun completeOnboarding()
}

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    private val store: LearningPreferencesStore,
    private val tokenStore: TokenStore,
) : PreferencesRepository {
    override val preferences: Flow<LearningPreferences> = store.preferences

    override suspend fun current() = store.current()

    override val onboardingDone: Flow<Boolean> = tokenStore.onboardingDone

    override suspend fun completeOnboarding() { tokenStore.setOnboardingDone() }

    override suspend fun save(prefs: LearningPreferences) { store.save(prefs) }
}
