package com.nusaka.app.domain

import com.nusaka.app.domain.model.Exercise
import com.nusaka.app.domain.model.ExerciseAnswer

object AnswerChecker {
    private fun normalize(s: String) = s.trim().replace(Regex("\\s+"), " ").lowercase()

    fun isCorrect(exercise: Exercise, answer: ExerciseAnswer): Boolean = when (exercise) {
        is Exercise.MultipleChoice ->
            (answer as? ExerciseAnswer.Choice)?.selectedOptionId == exercise.correctOptionId
        is Exercise.Translation ->
            (answer as? ExerciseAnswer.Text)?.let { a -> exercise.acceptedAnswers.any { normalize(it) == normalize(a.text) } } ?: false
        is Exercise.FillBlank ->
            (answer as? ExerciseAnswer.Text)?.let { a -> exercise.acceptedAnswers.any { normalize(it) == normalize(a.text) } } ?: false
        is Exercise.WordOrder ->
            (answer as? ExerciseAnswer.Order)?.tokenIds == exercise.correctTokenIds
        is Exercise.Matching ->
            (answer as? ExerciseAnswer.Pairs)?.pairs?.toSet() == exercise.pairs.toSet()
    }
}
