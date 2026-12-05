package com.nusaka.app.feature.learning

import com.nusaka.app.core.model.UserStats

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
