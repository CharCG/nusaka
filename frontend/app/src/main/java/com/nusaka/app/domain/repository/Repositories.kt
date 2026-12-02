package com.nusaka.app.domain.repository

import com.nusaka.app.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val isLoggedIn: Flow<Boolean>
    suspend fun login(email: String, password: String): Result<Unit>
    suspend fun register(username: String, nickname: String?, email: String, password: String): Result<Unit>
    suspend fun forgotPassword(email: String): Result<Unit>
    suspend fun resetPassword(token: String, password: String): Result<Unit>
    suspend fun logout()
}

interface UserRepository {
    suspend fun getProfile(): Result<User>
    suspend fun updateProfile(username: String?, nickname: String?): Result<User>
}

interface LearningRepository {
    suspend fun getLanguages(): Result<List<Language>>
    suspend fun getPath(languageCode: String): Result<LearningPath>
    suspend fun startLesson(lessonId: String): Result<LessonSession>
    suspend fun finishLesson(attemptId: String, mistakes: Int): Result<LessonResult>
}

interface StoryRepository {
    suspend fun getStories(): Result<List<Story>>
    suspend fun getStoryPages(storyId: String): Result<StoryContent>
    suspend fun unlockStory(storyId: String): Result<Unit>
    suspend fun completeStory(storyId: String): Result<StoryCompletion>

    suspend fun saveLastReadPage(storyId: String, page: Int)
    suspend fun getLastReadPage(storyId: String): Int?

    val downloads: Flow<List<DownloadedStory>>
    suspend fun download(storyId: String): Result<Unit>
    suspend fun removeDownload(storyId: String)
}

interface ConnectivityMonitor {
    val isOnline: Flow<Boolean>
    fun isOnlineNow(): Boolean
}

interface StoryNarrator {
    val state: StateFlow<Narration>
    fun play(story: StoryContent, page: Int, wholeStory: Boolean)
    fun pause()
    fun resume()
    fun seekBy(seconds: Int)
    fun seekTo(fraction: Float)
    fun goToPage(page: Int)
    fun setSpeed(speed: Float)
    fun setVoice(voice: NarratorVoice)
    fun speak(text: String)
    fun speakWord(word: String, languageCode: String)
    fun stop()
}

interface RewardRepository {
    suspend fun getDailyStatus(): Result<DailyRewardStatus>
    suspend fun claimDaily(): Result<DailyRewardClaim>
}

interface ShopRepository {
    suspend fun getItems(): Result<List<ShopItem>>
    suspend fun purchase(itemId: String): Result<Unit>
}

interface LeaderboardRepository {
    suspend fun getLeaderboard(page: Int = 1, limit: Int = 20): Result<LeaderboardPage>
    suspend fun getMyRank(): Result<LeaderboardEntry>
}

interface PreferencesRepository {
    val preferences: Flow<LearningPreferences>
    suspend fun current(): LearningPreferences
    suspend fun save(prefs: LearningPreferences)
    val onboardingDone: Flow<Boolean>
    suspend fun completeOnboarding()
}

interface QuestRepository {
    suspend fun getQuests(): Result<List<Quest>>
    suspend fun claim(questId: String): Result<Unit>
}

interface ReminderScheduler {
    fun enable(hour: Int, minute: Int)
    fun disable()
}
