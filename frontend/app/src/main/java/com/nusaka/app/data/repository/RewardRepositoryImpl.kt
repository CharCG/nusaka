package com.nusaka.app.data.repository

import com.nusaka.app.data.remote.ApiService
import com.nusaka.app.data.remote.inIndonesian
import com.nusaka.app.data.remote.safeApiCall
import com.nusaka.app.domain.model.DailyRewardClaim
import com.nusaka.app.domain.model.DailyRewardStatus
import com.nusaka.app.domain.repository.RewardRepository
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RewardRepositoryImpl @Inject constructor(private val api: ApiService) : RewardRepository {
    override suspend fun getDailyStatus() = safeApiCall({ api.getDailyStatus() }) {
        DailyRewardStatus(it!!.isAvailable, it.nextAvailableAt?.let { t -> runCatching { Instant.parse(t) }.getOrNull() })
    }

    override suspend fun claimDaily() =
        safeApiCall({ api.claimDaily() }) { DailyRewardClaim(it!!.rewards.energy, it.rewards.gems) }.inIndonesian()
}
