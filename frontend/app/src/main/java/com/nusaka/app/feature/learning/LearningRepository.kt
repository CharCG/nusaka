package com.nusaka.app.feature.learning

import com.nusaka.app.core.model.Language
import com.nusaka.app.core.network.inIndonesian
import com.nusaka.app.core.network.safeApiCall
import com.nusaka.app.core.network.toDomain
import com.nusaka.app.core.storage.PreferencesRepository
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

interface LearningRepository {
    suspend fun getLanguages(): Result<List<Language>>
    suspend fun resolveActiveLanguage(): Result<Language>
    suspend fun getPath(languageCode: String): Result<LearningPath>
    suspend fun startLesson(lessonId: String): Result<LessonSession>
    suspend fun finishLesson(attemptId: String, mistakes: Int): Result<LessonResult>
}

@Singleton
class LearningRepositoryImpl @Inject constructor(
    private val api: LearningApi,
    private val prefs: PreferencesRepository,
) : LearningRepository {
    private var cachedLanguages: List<Language>? = null

    override suspend fun getLanguages(): Result<List<Language>> {
        cachedLanguages?.let { return Result.success(it) }
        return safeApiCall({ api.getLanguages() }) { list -> list.orEmpty().map { Language(it.code, it.name) } }
            .onSuccess { if (it.isNotEmpty()) cachedLanguages = it }
    }

    override suspend fun resolveActiveLanguage(): Result<Language> {
        val saved = prefs.current().languageCode
        val langs = getLanguages()
        val list = langs.getOrNull()
        if (saved != null) {
            return Result.success(list?.firstOrNull { it.code == saved } ?: Language(saved, ""))
        }
        val first = list?.firstOrNull()
        return if (first != null) Result.success(first)
        else Result.failure(langs.exceptionOrNull() ?: Exception("Daftar bahasa belum tersedia"))
    }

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
