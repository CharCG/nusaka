package com.nusaka.app.data.repository

import com.nusaka.app.data.remote.ApiService
import com.nusaka.app.data.remote.dto.PageMetaDto
import com.nusaka.app.data.remote.inIndonesian
import com.nusaka.app.data.remote.safeApiCall
import com.nusaka.app.domain.model.LeaderboardEntry
import com.nusaka.app.domain.model.LeaderboardPage
import com.nusaka.app.domain.repository.LeaderboardRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LeaderboardRepositoryImpl @Inject constructor(private val api: ApiService) : LeaderboardRepository {
    override suspend fun getLeaderboard(page: Int, limit: Int): Result<LeaderboardPage> {
        var meta: PageMetaDto? = null
        return safeApiCall({ api.getLeaderboard(page, limit.coerceIn(1, 100)).also { meta = it.meta } }) { l ->
            l.orEmpty().map { LeaderboardEntry(it.rank, it.userId, it.nickname ?: it.username, it.xp, false, it.username, it.currentStreak) }
        }.map { rows ->
            LeaderboardPage(rows, page, meta?.hasNext ?: (rows.size == limit), meta?.total ?: rows.size)
        }.inIndonesian()
    }

    override suspend fun getMyRank() = safeApiCall({ api.getMyRank() }) { d ->
        LeaderboardEntry(d!!.rank, d.userId, d.nickname ?: d.username, d.xp, isCurrentUser = true, d.username, d.currentStreak)
    }.inIndonesian()
}
