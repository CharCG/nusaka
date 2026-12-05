package com.nusaka.app.core.model

import java.time.DayOfWeek
import java.time.LocalDate

data class WeekDay(val label: String, val date: LocalDate, val state: State) {
    enum class State { DONE, TODAY, MISSED, FUTURE }
}

object StreakWeek {
    private val labels = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

    fun of(today: LocalDate, currentStreak: Int, lastStreakDate: LocalDate?): List<WeekDay>? {
        if (currentStreak > 0 && lastStreakDate == null) return null
        val monday = today.with(DayOfWeek.MONDAY)
        return (0..6).map { i ->
            val day = monday.plusDays(i.toLong())
            val inStreak = lastStreakDate != null && currentStreak > 0 &&
                !day.isAfter(lastStreakDate) && day.isAfter(lastStreakDate.minusDays(currentStreak.toLong()))
            val state = when {
                inStreak -> WeekDay.State.DONE
                day == today -> WeekDay.State.TODAY
                day.isAfter(today) -> WeekDay.State.FUTURE
                else -> WeekDay.State.MISSED
            }
            WeekDay(labels[i], day, state)
        }
    }
}
