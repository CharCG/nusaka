package com.nusaka.app.feature.profile

import com.nusaka.app.core.model.UserStats
import com.nusaka.app.core.network.ApiResponse
import com.nusaka.app.core.network.StatsDto
import com.nusaka.app.core.network.toDomain
import com.nusaka.app.core.network.toLocalDate
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH

interface UserApi {
    @GET("users/me") suspend fun getProfile(): ApiResponse<UserDto>
    @PATCH("users/me") suspend fun updateProfile(@Body body: UpdateProfileRequest): ApiResponse<UserDto>
}

@Serializable data class InventoryDto(val streakFreeze: Int = 0)
@Serializable data class AchievementInfoDto(val code: String, val name: String, val description: String? = null)
@Serializable data class UserAchievementDto(val achievement: AchievementInfoDto)
@Serializable
data class UserDto(
    val id: String,
    val username: String,
    val nickname: String? = null,
    val email: String,
    val stats: StatsDto? = null,
    val inventory: InventoryDto? = null,
    val achievements: List<UserAchievementDto> = emptyList(),
    val createdAt: String? = null,
)
@Serializable data class UpdateProfileRequest(val username: String? = null, val nickname: String? = null)

internal fun UserDto.toDomain() = User(
    id = id, username = username, nickname = nickname, email = email,
    stats = stats?.toDomain() ?: UserStats(0, 0, 0, 0, 0),
    streakFreeze = inventory?.streakFreeze ?: 0,
    achievements = achievements.map { Achievement(it.achievement.code, it.achievement.name, it.achievement.description) },
    joinedAt = createdAt.toLocalDate(),
)
