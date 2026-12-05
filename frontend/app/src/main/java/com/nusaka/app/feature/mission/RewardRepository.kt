package com.nusaka.app.feature.mission

import com.nusaka.app.core.network.inIndonesian
import com.nusaka.app.core.network.safeApiCall
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

data class DailyRewardStatus(val isAvailable: Boolean, val nextAvailableAt: Instant? = null)

data class DailyRewardClaim(val energy: Int, val gems: Int)

interface RewardRepository {
    suspend fun getDailyStatus(): Result<DailyRewardStatus>
    suspend fun claimDaily(): Result<DailyRewardClaim>
}

@Singleton
class RewardRepositoryImpl @Inject constructor(private val api: MissionApi) : RewardRepository {
    override suspend fun getDailyStatus() = safeApiCall({ api.getDailyStatus() }) {
        DailyRewardStatus(it!!.isAvailable, it.nextAvailableAt?.let { t -> runCatching { Instant.parse(t) }.getOrNull() })
    }

    override suspend fun claimDaily() =
        safeApiCall({ api.claimDaily() }) { DailyRewardClaim(it!!.rewards.energy, it.rewards.gems) }.inIndonesian()
}
