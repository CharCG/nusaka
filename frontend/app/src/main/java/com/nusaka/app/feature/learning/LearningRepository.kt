package com.nusaka.app.feature.learning

import com.nusaka.app.core.model.Language
import com.nusaka.app.core.network.inIndonesian
import com.nusaka.app.core.network.safeApiCall
import com.nusaka.app.core.network.toDomain
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

interface LearningRepository {
    suspend fun getLanguages(): Result<List<Language>>
    suspend fun getPath(languageCode: String): Result<LearningPath>
    suspend fun startLesson(lessonId: String): Result<LessonSession>
    suspend fun finishLesson(attemptId: String, mistakes: Int): Result<LessonResult>
}

@Singleton
class LearningRepositoryImpl @Inject constructor(private val api: LearningApi) : LearningRepository {
    override suspend fun getLanguages() =
        safeApiCall({ api.getLanguages() }) { list -> list.orEmpty().map { Language(it.code, it.name) } }

    override suspend fun getPath(languageCode: String) =
        safeApiCall({ api.getPath(languageCode) }) { it!!.toDomain() }.inIndonesian()

    override suspend fun startLesson(lessonId: String) =
        safeApiCall({ api.startLesson(lessonId, StartLessonRequest(UUID.randomUUID().toString())) }) { d ->
            d!!
            LessonSession(d.attemptId, d.lesson.id, d.lesson.title, d.energy, d.isReplay, d.lesson.exercises.map { it.toDomain() })
        }.inIndonesian()

    override suspend fun finishLesson(attemptId: String, mistakes: Int) =
        safeApiCall({ api.finishLesson(attemptId, FinishLessonRequest(completed = true, mistakes = mistakes)) }) { d ->
            d!!
            LessonResult(
                d.status == "COMPLETED", d.mistakes, d.isPerfect, d.stats.toDomain(),
                xpEarned = d.rewards.xp, gemsEarned = d.rewards.gems, firstCompletion = d.firstCompletion,
            )
        }.inIndonesian()
}
