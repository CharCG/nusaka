package com.nusaka.app.feature.leaderboard

import com.nusaka.app.core.network.ApiResponse
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

interface LeaderboardApi {
    @GET("leaderboard/me") suspend fun getMyRank(): ApiResponse<MyRankDto>
    @GET("leaderboard") suspend fun getLeaderboard(@Query("page") page: Int, @Query("limit") limit: Int): ApiResponse<List<LeaderboardEntryDto>>
}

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
