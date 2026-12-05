package com.nusaka.app.feature.leaderboard

import com.nusaka.app.core.network.PageMetaDto
import com.nusaka.app.core.network.inIndonesian
import com.nusaka.app.core.network.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

data class LeaderboardEntry(
    val rank: Int,
    val userId: String,
    val displayName: String,
    val xp: Int,
    val isCurrentUser: Boolean,
    val username: String? = null,
    val currentStreak: Int = 0,
)

data class LeaderboardPage(val entries: List<LeaderboardEntry>, val hasNext: Boolean)

interface LeaderboardRepository {
    suspend fun getLeaderboard(page: Int = 1, limit: Int = 20): Result<LeaderboardPage>
    suspend fun getMyRank(): Result<LeaderboardEntry>
}

@Singleton
class LeaderboardRepositoryImpl @Inject constructor(private val api: LeaderboardApi) : LeaderboardRepository {
    override suspend fun getLeaderboard(page: Int, limit: Int): Result<LeaderboardPage> {
        var meta: PageMetaDto? = null
        return safeApiCall({ api.getLeaderboard(page, limit.coerceIn(1, 100)).also { meta = it.meta } }) { l ->
            l.orEmpty().map { LeaderboardEntry(it.rank, it.userId, it.nickname ?: it.username, it.xp, false, it.username, it.currentStreak) }
        }.map { rows ->
            LeaderboardPage(rows, meta?.hasNext ?: (rows.size == limit))
        }.inIndonesian()
    }

    override suspend fun getMyRank() = safeApiCall({ api.getMyRank() }) { d ->
        LeaderboardEntry(d!!.rank, d.userId, d.nickname ?: d.username, d.xp, isCurrentUser = true, d.username, d.currentStreak)
    }.inIndonesian()
}
