package com.nusaka.app.data.repository

import com.nusaka.app.data.remote.ApiService
import com.nusaka.app.data.remote.safeApiCall
import com.nusaka.app.data.remote.toDomain
import com.nusaka.app.domain.model.Story
import com.nusaka.app.domain.model.StoryCompletion
import com.nusaka.app.domain.model.StoryContent
import javax.inject.Inject

interface StorySource {
    suspend fun getStories(): Result<List<Story>>
    suspend fun getStoryPages(storyId: String): Result<StoryContent>
    suspend fun unlockStory(storyId: String): Result<Unit>
    suspend fun completeStory(storyId: String): Result<StoryCompletion>
}

class RemoteStorySource @Inject constructor(private val api: ApiService) : StorySource {
    override suspend fun getStories() = safeApiCall({ api.getStories() }) { l -> l.orEmpty().map { it.toDomain() } }.inIndonesian()
    override suspend fun getStoryPages(storyId: String) = safeApiCall({ api.getStoryPages(storyId) }) { it!!.toDomain() }.inIndonesian()
    override suspend fun unlockStory(storyId: String) = safeApiCall({ api.unlockStory(storyId) }) { }.inIndonesian()
    override suspend fun completeStory(storyId: String) = safeApiCall({ api.completeStory(storyId) }) { d ->
        StoryCompletion(xpReward = d!!.xpReward, firstCompletion = d.firstCompletion, totalXp = d.stats.xp)
    }.inIndonesian()
}
