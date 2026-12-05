package com.nusaka.app.feature.mission

import com.nusaka.app.core.network.ApiResponse
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import java.time.Instant

interface MissionApi {
    @GET("quests") suspend fun getQuests(): ApiResponse<List<QuestDto>>
    @POST("quests/{id}/claim") suspend fun claimQuest(@Path("id") id: String): ApiResponse<JsonElement>
    @GET("rewards/daily") suspend fun getDailyStatus(): ApiResponse<DailyStatusDto>
    @POST("rewards/daily/claim") suspend fun claimDaily(): ApiResponse<DailyClaimDto>
}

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

@Serializable data class DailyStatusDto(val isAvailable: Boolean, val nextAvailableAt: String? = null)
@Serializable data class RewardAmountDto(val energy: Int, val gems: Int)
@Serializable data class DailyClaimDto(val rewards: RewardAmountDto)

internal fun QuestDto.toDomain() = Quest(
    id = id, code = code, name = name, description = description,
    period = if (period == "WEEKLY") QuestPeriod.WEEKLY else QuestPeriod.DAILY,
    target = target, progress = progress.coerceAtMost(target),
    rewardXp = rewardXp, rewardGems = rewardGems, rewardEnergy = rewardEnergy,
    isCompleted = isCompleted, isClaimed = isClaimed,
    resetsAt = resetsAt?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() },
)
