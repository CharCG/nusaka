package com.nusaka.app.data.repository

import com.nusaka.app.data.remote.ApiService
import com.nusaka.app.data.remote.dto.FinishLessonRequest
import com.nusaka.app.data.remote.dto.StartLessonRequest
import com.nusaka.app.data.remote.inIndonesian
import com.nusaka.app.data.remote.safeApiCall
import com.nusaka.app.data.remote.toDomain
import com.nusaka.app.domain.model.Language
import com.nusaka.app.domain.model.LessonResult
import com.nusaka.app.domain.model.LessonSession
import com.nusaka.app.domain.repository.LearningRepository
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LearningRepositoryImpl @Inject constructor(private val api: ApiService) : LearningRepository {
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
