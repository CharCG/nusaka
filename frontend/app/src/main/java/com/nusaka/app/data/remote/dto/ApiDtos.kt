package com.nusaka.app.data.remote.dto

import com.nusaka.app.domain.model.PasswordResetChallenge
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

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

@Serializable data class LoginRequest(val email: String, val password: String)
@Serializable data class RegisterRequest(val username: String, val nickname: String? = null, val email: String, val password: String)
@Serializable data class ForgotPasswordRequest(val email: String)
@Serializable data class ForgotPasswordResponseDto(
    val cooldownSeconds: Int = PasswordResetChallenge.DEFAULT_COOLDOWN_SECONDS,
    val expiresInMinutes: Int = PasswordResetChallenge.DEFAULT_EXPIRES_MINUTES,
)
@Serializable data class VerifyResetOtpRequest(val email: String, val otp: String)
@Serializable data class VerifyResetOtpResponseDto(val resetToken: String)
@Serializable data class ResetPasswordRequest(val token: String, val password: String)
@Serializable data class TokenDto(val accessToken: String, val refreshToken: String? = null)
@Serializable data class RefreshRequest(val refreshToken: String)

@Serializable
data class StatsDto(
    val xp: Int,
    val energy: Int,
    val gems: Int,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastStreakDate: String? = null,
)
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

@Serializable data class LanguageDto(val id: String, val code: String, val name: String)
@Serializable data class CountDto(val exercises: Int = 0)
@Serializable
data class LessonSummaryDto(
    val id: String, val title: String, val order: Int,
    @SerialName("_count") val count: CountDto = CountDto(),
    val isUnlocked: Boolean, val isCompleted: Boolean,
)
@Serializable data class ChapterDto(val id: String, val title: String, val order: Int, val lessons: List<LessonSummaryDto>)
@Serializable data class UnitDto(val id: String, val title: String, val order: Int, val chapters: List<ChapterDto>)
@Serializable data class PathDto(val id: String, val code: String, val name: String, val units: List<UnitDto>)

@Serializable data class ExerciseDto(val id: String, val type: String, val order: Int, val question: JsonObject, val answer: JsonObject)
@Serializable data class LessonDto(val id: String, val title: String, val order: Int, val exercises: List<ExerciseDto>)
@Serializable data class StartLessonRequest(val requestId: String)
@Serializable data class StartLessonDto(
    val attemptId: String,
    val status: String,
    val energy: Int,
    val isReplay: Boolean,
    val lesson: LessonDto,
)
@Serializable data class FinishLessonRequest(val completed: Boolean, val mistakes: Int)
@Serializable data class LessonRewardsDto(val xp: Int = 0, val gems: Int = 0)
@Serializable
data class FinishLessonDto(
    val attemptId: String, val status: String, val mistakes: Int, val isPerfect: Boolean,
    val firstCompletion: Boolean = false, val rewards: LessonRewardsDto = LessonRewardsDto(), val stats: StatsDto,
)

@Serializable data class StoryLanguageDto(val code: String, val name: String)
@Serializable
data class StoryDto(
    val id: String, val title: String, val description: String? = null,
    val coverImageUrl: String? = null,
    val language: StoryLanguageDto, val pageCount: Int, val unlockPrice: Int,
    val isUnlocked: Boolean, val isCompleted: Boolean,
)
@Serializable data class StoryPageDto(val id: String, val order: Int, val content: String, val imageUrl: String? = null)
@Serializable
data class StoryPagesDto(
    val id: String, val title: String, val pages: List<StoryPageDto>,
    val coverImageUrl: String? = null,
    val language: StoryLanguageDto? = null,
)
@Serializable data class StoryStatsDto(val xp: Int, val currentStreak: Int = 0)
@Serializable data class CompleteStoryDto(val storyId: String, val firstCompletion: Boolean, val xpReward: Int, val stats: StoryStatsDto)

@Serializable data class DailyStatusDto(val isAvailable: Boolean, val nextAvailableAt: String? = null)
@Serializable data class RewardAmountDto(val energy: Int, val gems: Int)
@Serializable data class DailyClaimDto(val rewards: RewardAmountDto)
@Serializable
data class ShopItemDto(
    val id: String, val code: String, val name: String, val description: String? = null,
    val type: String, val price: Int, val amount: Int,
)
@Serializable data class PurchaseRequest(val requestId: String)

@Serializable data class MyRankDto(
    val rank: Int,
    val userId: String,
    val username: String,
    val nickname: String? = null,
    val xp: Int,
    val currentStreak: Int = 0,
)
@Serializable
data class LeaderboardEntryDto(
    val rank: Int,
    val userId: String,
    val username: String,
    val nickname: String? = null,
    val xp: Int,
    val currentStreak: Int = 0,
)

@Serializable data class QuestDto(
    val id: String,
    val code: String,
    val name: String,
    val description: String? = null,
    val period: String,
    val target: Int,
    val rewardXp: Int = 0,
    val rewardGems: Int = 0,
    val rewardEnergy: Int = 0,
    val progress: Int = 0,
    val isCompleted: Boolean = false,
    val isClaimed: Boolean = false,
    val resetsAt: String? = null,
)
