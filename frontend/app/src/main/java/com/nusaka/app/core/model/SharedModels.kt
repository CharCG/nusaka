package com.nusaka.app.core.model

import java.io.IOException
import java.time.LocalDate

data class UserStats(
    val xp: Int,
    val energy: Int,
    val gems: Int,
    val currentStreak: Int,
    val longestStreak: Int,
    val lastStreakDate: LocalDate? = null,
)

data class Language(val code: String, val name: String)

class InsufficientEnergyException : Exception("Energi tidak cukup")

class NoConnectionException : IOException("Tidak ada koneksi internet")

data class PasswordResetChallenge(
    val cooldownSeconds: Int = DEFAULT_COOLDOWN_SECONDS,
    val expiresInMinutes: Int = DEFAULT_EXPIRES_MINUTES,
) {
    companion object {
        const val DEFAULT_COOLDOWN_SECONDS = 60
        const val DEFAULT_EXPIRES_MINUTES = 10
    }
}
