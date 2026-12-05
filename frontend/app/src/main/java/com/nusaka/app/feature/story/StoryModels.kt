package com.nusaka.app.feature.story

data class Story(
    val id: String,
    val title: String,
    val description: String?,
    val coverImageUrl: String? = null,
    val languageCode: String,
    val languageName: String,
    val pageCount: Int,
    val unlockPrice: Int,
    val isUnlocked: Boolean,
    val isCompleted: Boolean,
    val lastReadPage: Int? = null,
    val download: StoryDownload? = null,
) {
    val isInProgress get() = isUnlocked && !isCompleted && lastReadPage != null
}

data class StoryDownload(val sizeBytes: Long, val savedAt: Long)

data class StoryPage(
    val id: String,
    val order: Int,
    val content: String,
    val imageUrl: String? = null,
)

data class StoryContent(
    val id: String,
    val title: String,
    val coverImageUrl: String? = null,
    val languageCode: String,
    val languageName: String,
    val pages: List<StoryPage>,
)

data class StoryCompletion(val xpReward: Int, val firstCompletion: Boolean, val currentStreak: Int = 0)

data class DownloadedStory(
    val id: String,
    val title: String,
    val coverImageUrl: String? = null,
    val languageCode: String,
    val languageName: String,
    val pageCount: Int,
    val sizeBytes: Long,
    val lastReadPage: Int?,
)
