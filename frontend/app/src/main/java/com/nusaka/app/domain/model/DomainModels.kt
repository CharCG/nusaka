package com.nusaka.app.domain.model

import java.io.IOException
import java.time.Instant
import java.time.LocalDate

data class UserStats(
    val xp: Int,
    val energy: Int,
    val gems: Int,
    val currentStreak: Int,
    val longestStreak: Int,
    val lastStreakDate: LocalDate? = null,
)

data class Achievement(
    val code: String,
    val name: String,
    val description: String?,
)

data class User(
    val id: String,
    val username: String,
    val nickname: String?,
    val email: String,
    val stats: UserStats,
    val streakFreeze: Int,
    val achievements: List<Achievement>,
    val joinedAt: LocalDate? = null,
) {
    val displayName: String get() = nickname?.takeIf { it.isNotBlank() } ?: username
}

data class Language(val code: String, val name: String)

data class LearningPath(
    val languageCode: String,
    val languageName: String,
    val units: List<PathUnit>,
)

data class PathUnit(val id: String, val title: String, val order: Int, val chapters: List<Chapter>)

data class Chapter(val id: String, val title: String, val order: Int, val lessons: List<LessonSummary>)

data class LessonSummary(
    val id: String,
    val title: String,
    val order: Int,
    val exerciseCount: Int,
    val isUnlocked: Boolean,
    val isCompleted: Boolean,
)

data class Option(val id: String, val text: String)

data class MatchPair(val leftId: String, val rightId: String)

sealed interface Exercise {
    val id: String
    val prompt: String

    data class MultipleChoice(
        override val id: String,
        override val prompt: String,
        val options: List<Option>,
        val correctOptionId: String,
    ) : Exercise

    data class Translation(
        override val id: String,
        override val prompt: String,
        val text: String,
        val acceptedAnswers: List<String>,
    ) : Exercise

    data class FillBlank(
        override val id: String,
        override val prompt: String,
        val sentence: String,
        val acceptedAnswers: List<String>,
    ) : Exercise

    data class WordOrder(
        override val id: String,
        override val prompt: String,
        val tokens: List<Option>,
        val correctTokenIds: List<String>,
    ) : Exercise

    data class Matching(
        override val id: String,
        override val prompt: String,
        val left: List<Option>,
        val right: List<Option>,
        val pairs: List<MatchPair>,
    ) : Exercise
}

sealed interface ExerciseAnswer {
    data class Choice(val selectedOptionId: String) : ExerciseAnswer
    data class Text(val text: String) : ExerciseAnswer
    data class Order(val tokenIds: List<String>) : ExerciseAnswer
    data class Pairs(val pairs: List<MatchPair>) : ExerciseAnswer
}

data class SubmittedAnswer(val exerciseId: String, val answer: ExerciseAnswer)

data class LessonSession(
    val attemptId: String,
    val lessonId: String,
    val title: String,
    val energy: Int,
    val isReplay: Boolean,
    val exercises: List<Exercise>,
)

data class LessonResult(
    val completed: Boolean,
    val mistakes: Int,
    val isPerfect: Boolean,
    val stats: UserStats,
    val xpEarned: Int = 0,
    val gemsEarned: Int = 0,
    val firstCompletion: Boolean = false,
)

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

class InsufficientEnergyException : Exception("Energi tidak cukup")

class NoConnectionException : IOException("Tidak ada koneksi internet")

data class DailyRewardStatus(val isAvailable: Boolean, val nextAvailableAt: Instant? = null)

data class DailyRewardClaim(val energy: Int, val gems: Int)

enum class ShopItemType { ENERGY, GEMS, STREAK_FREEZE }

data class ShopItem(
    val id: String,
    val name: String,
    val description: String?,
    val type: ShopItemType,
    val price: Int,
    val amount: Int,
)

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

data class PasswordResetChallenge(
    val cooldownSeconds: Int = DEFAULT_COOLDOWN_SECONDS,
    val expiresInMinutes: Int = DEFAULT_EXPIRES_MINUTES,
) {
    companion object {
        const val DEFAULT_COOLDOWN_SECONDS = 60
        const val DEFAULT_EXPIRES_MINUTES = 10
    }
}
