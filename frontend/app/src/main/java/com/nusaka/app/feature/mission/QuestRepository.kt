package com.nusaka.app.feature.mission

import com.nusaka.app.core.network.inIndonesian
import com.nusaka.app.core.network.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

enum class QuestPeriod { DAILY, WEEKLY }

data class Quest(
    val id: String,
    val code: String,
    val name: String,
    val description: String?,
    val period: QuestPeriod,
    val target: Int,
    val progress: Int,
    val rewardXp: Int,
    val rewardGems: Int,
    val rewardEnergy: Int,
    val isCompleted: Boolean,
    val isClaimed: Boolean,
    val resetsAt: Long?,
)

interface QuestRepository {
    suspend fun getQuests(): Result<List<Quest>>
    suspend fun claim(questId: String): Result<Unit>
}

@Singleton
class QuestRepositoryImpl @Inject constructor(private val api: MissionApi) : QuestRepository {
    override suspend fun getQuests() =
        safeApiCall({ api.getQuests() }) { list -> list.orEmpty().map { it.toDomain() } }

    override suspend fun claim(questId: String) =
        safeApiCall({ api.claimQuest(questId) }) { }.inIndonesian()
}
