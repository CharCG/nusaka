package com.nusaka.app.feature.learning

import com.nusaka.app.core.network.ApiResponse
import com.nusaka.app.core.network.StatsDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface LearningApi {
    @GET("languages") suspend fun getLanguages(): ApiResponse<List<LanguageDto>>
    @GET("languages/{code}/path") suspend fun getPath(@Path("code") code: String): ApiResponse<PathDto>
    @POST("lessons/{id}/start") suspend fun startLesson(@Path("id") id: String, @Body body: StartLessonRequest): ApiResponse<StartLessonDto>
    @POST("lessons/attempts/{id}/finish") suspend fun finishLesson(@Path("id") id: String, @Body body: FinishLessonRequest): ApiResponse<FinishLessonDto>
}

@Serializable data class LanguageDto(val id: String, val code: String, val name: String)
@Serializable data class CountDto(val exercises: Int = 0)
@Serializable
data class LessonSummaryDto(
    val id: String, val title: String, val order: Int,
    @SerialName("_count") val count: CountDto = CountDto(),
    val isUnlocked: Boolean, val isCompleted: Boolean,
)
@Serializable data class ChapterDto(val id: String, val title: String, val order: Int, val lessons: List<LessonSummaryDto>)
@Serializable data class UnitDto(val id: String, val title: String, val order: Int, val chapters: List<ChapterDto>)
@Serializable data class PathDto(val id: String, val code: String, val name: String, val units: List<UnitDto>)

@Serializable data class ExerciseDto(val id: String, val type: String, val order: Int, val question: JsonObject, val answer: JsonObject)
@Serializable data class LessonDto(val id: String, val title: String, val order: Int, val exercises: List<ExerciseDto>)
@Serializable data class StartLessonRequest(val requestId: String)
@Serializable data class StartLessonDto(
    val attemptId: String,
    val status: String,
    val energy: Int,
    val isReplay: Boolean,
    val lesson: LessonDto,
)
@Serializable data class FinishLessonRequest(val completed: Boolean, val mistakes: Int)
@Serializable data class LessonRewardsDto(val xp: Int = 0, val gems: Int = 0)
@Serializable
data class FinishLessonDto(
    val attemptId: String, val status: String, val mistakes: Int, val isPerfect: Boolean,
    val firstCompletion: Boolean = false, val rewards: LessonRewardsDto = LessonRewardsDto(), val stats: StatsDto,
)

internal fun PathDto.toDomain() = LearningPath(
    languageCode = code, languageName = name,
    units = units.map { u ->
        PathUnit(u.id, u.title, u.order, u.chapters.map { c ->
            Chapter(c.id, c.title, c.order, c.lessons.map { l ->
                LessonSummary(l.id, l.title, l.order, l.count.exercises, l.isUnlocked, l.isCompleted)
            })
        })
    },
)

private fun JsonObject.str(key: String) = this[key]?.jsonPrimitive?.content.orEmpty()
private fun JsonObject.options(key: String) = this[key]?.jsonArray.orEmpty().map {
    val o = it.jsonObject; Option(o.str("id"), o.str("text"))
}
private fun JsonObject.strings(key: String) = this[key]?.jsonArray.orEmpty().map { it.jsonPrimitive.content }
private fun JsonObject.pairs() = this["pairs"]?.jsonArray.orEmpty().map {
    val o = it.jsonObject; MatchPair(o.str("leftId"), o.str("rightId"))
}

internal fun ExerciseDto.toDomain(): Exercise {
    val q = question; val a = answer
    return when (type) {
        "MULTIPLE_CHOICE" -> Exercise.MultipleChoice(id, q.str("prompt"), q.options("options"), a.str("correctOptionId"))
        "TRANSLATION" -> Exercise.Translation(id, q.str("prompt"), q.str("text"), a.strings("acceptedAnswers"))
        "FILL_BLANK" -> Exercise.FillBlank(id, q.str("prompt"), q.str("sentence"), a.strings("acceptedAnswers"))
        "WORD_ORDER" -> Exercise.WordOrder(id, q.str("prompt"), q.options("tokens"), a.strings("correctTokenIds"))
        "MATCHING" -> Exercise.Matching(id, q.str("prompt"), q.options("left"), q.options("right"), a.pairs())
        else -> error("Unknown exercise type $type")
    }
}
