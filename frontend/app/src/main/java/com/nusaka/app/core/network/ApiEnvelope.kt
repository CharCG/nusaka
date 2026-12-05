package com.nusaka.app.core.network

import com.nusaka.app.core.model.UserStats
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
data class ApiResponse<T>(
    val success: Boolean,
    val statusCode: Int,
    val message: String,
    val data: T? = null,
    val meta: PageMetaDto? = null,
)

@Serializable
data class PageMetaDto(val hasNext: Boolean = false)

@Serializable
data class StatsDto(
    val xp: Int,
    val energy: Int,
    val gems: Int,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastStreakDate: String? = null,
)

@Serializable data class TokenDto(val accessToken: String, val refreshToken: String? = null)

@Serializable data class RefreshRequest(val refreshToken: String)

internal fun StatsDto.toDomain() = UserStats(xp, energy, gems, currentStreak, longestStreak, lastStreakDate.toLocalDate())

internal fun String?.toLocalDate(): LocalDate? =
    this?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
