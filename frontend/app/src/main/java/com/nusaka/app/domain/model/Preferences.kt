package com.nusaka.app.domain.model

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
        const val DEFAULT_LANGUAGE = "jav"
        const val DEFAULT_REMINDER_HOUR = 19
    }
}
