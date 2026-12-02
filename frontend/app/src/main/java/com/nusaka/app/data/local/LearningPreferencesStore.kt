package com.nusaka.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.nusaka.app.domain.model.DailyGoal
import com.nusaka.app.domain.model.LearningPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LearningPreferencesStore @Inject constructor(@ApplicationContext private val context: Context) {
    private val language = stringPreferencesKey("pref_language_code")
    private val goal = intPreferencesKey("pref_daily_goal_minutes")
    private val reminder = booleanPreferencesKey("pref_reminder_enabled")
    private val reminderHour = intPreferencesKey("pref_reminder_hour")
    private val reminderMinute = intPreferencesKey("pref_reminder_minute")

    val preferences: Flow<LearningPreferences> = context.nusakaDataStore.data.map { p ->
        LearningPreferences(
            languageCode = p[language],
            dailyGoal = DailyGoal.fromMinutes(p[goal]),
            reminderEnabled = p[reminder] ?: false,
            reminderHour = p[reminderHour] ?: LearningPreferences.DEFAULT_REMINDER_HOUR,
            reminderMinute = p[reminderMinute] ?: 0,
        )
    }

    suspend fun current(): LearningPreferences = preferences.first()

    suspend fun save(prefs: LearningPreferences) = context.nusakaDataStore.edit { p ->
        prefs.languageCode?.let { p[language] = it } ?: p.remove(language)
        prefs.dailyGoal?.let { p[goal] = it.minutes } ?: p.remove(goal)
        p[reminder] = prefs.reminderEnabled
        p[reminderHour] = prefs.reminderHour
        p[reminderMinute] = prefs.reminderMinute
    }

    suspend fun disableReminder() {
        context.nusakaDataStore.edit { it[reminder] = false }
    }
}
