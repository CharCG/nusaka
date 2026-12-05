package com.nusaka.app.feature.story

import com.nusaka.app.core.network.ApiResponse
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface StoryApi {
    @GET("stories") suspend fun getStories(@Query("limit") limit: Int = 100): ApiResponse<List<StoryDto>>
    @GET("stories/{id}/pages") suspend fun getStoryPages(@Path("id") id: String): ApiResponse<StoryPagesDto>
    @POST("stories/{id}/unlock") suspend fun unlockStory(@Path("id") id: String): ApiResponse<JsonElement>
    @POST("stories/{id}/complete") suspend fun completeStory(@Path("id") id: String): ApiResponse<CompleteStoryDto>
}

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

internal fun StoryDto.toDomain() = Story(
    id, title, description, coverImageUrl, language.code, language.name, pageCount, unlockPrice, isUnlocked, isCompleted,
)

internal fun StoryPagesDto.toDomain() = StoryContent(
    id = id, title = title, coverImageUrl = coverImageUrl,
    languageCode = language?.code.orEmpty(), languageName = language?.name.orEmpty(),
    pages = pages.sortedBy { it.order }.map { p -> StoryPage(p.id, p.order, p.content, p.imageUrl) },
)
