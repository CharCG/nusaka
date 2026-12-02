package com.nusaka.app.data.remote

import com.nusaka.app.data.remote.dto.*
import com.nusaka.app.domain.model.*
import kotlinx.serialization.json.*
import java.time.Instant
import java.time.LocalDate

fun StatsDto.toDomain() = UserStats(xp, energy, gems, currentStreak, longestStreak)

fun UserDto.toDomain() = User(
    id = id, username = username, nickname = nickname, email = email,
    stats = stats?.toDomain() ?: UserStats(0, 0, 0, 0, 0),
    streakFreeze = inventory?.streakFreeze ?: 0,
    achievements = achievements.map { Achievement(it.achievement.code, it.achievement.name, it.achievement.description) },
    joinedAt = createdAt.toLocalDate(),
)

private fun String?.toLocalDate(): LocalDate? =
    this?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

fun PathDto.toDomain() = LearningPath(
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

fun ExerciseDto.toDomain(): Exercise {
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

fun ExerciseAnswer.toJson(): JsonObject = buildJsonObject {
    when (val a = this@toJson) {
        is ExerciseAnswer.Choice -> put("selectedOptionId", a.selectedOptionId)
        is ExerciseAnswer.Text -> put("text", a.text)
        is ExerciseAnswer.Order -> putJsonArray("tokenIds") { a.tokenIds.forEach { add(it) } }
        is ExerciseAnswer.Pairs -> putJsonArray("pairs") {
            a.pairs.forEach { p -> addJsonObject { put("leftId", p.leftId); put("rightId", p.rightId) } }
        }
    }
}

fun StoryDto.toDomain() = Story(
    id, title, description, language.code, language.name, pageCount, unlockPrice, isUnlocked, isCompleted,
)

fun StoryPagesDto.toDomain() = StoryContent(
    id = id, title = title,
    languageCode = language?.code.orEmpty(), languageName = language?.name.orEmpty(),
    pages = pages.sortedBy { it.order }.map { p ->
        StoryPage(p.id, p.order, p.content, p.translation?.takeIf { it.isNotBlank() })
    },
)

fun ShopItemDto.toDomain() = ShopItem(
    id, name, description,
    runCatching { ShopItemType.valueOf(type) }.getOrDefault(ShopItemType.ENERGY),
    price, amount,
)

fun QuestDto.toDomain() = Quest(
    id = id, code = code, name = name, description = description,
    period = if (period == "WEEKLY") QuestPeriod.WEEKLY else QuestPeriod.DAILY,
    target = target, progress = progress.coerceAtMost(target),
    rewardXp = rewardXp, rewardGems = rewardGems, rewardEnergy = rewardEnergy,
    isCompleted = isCompleted, isClaimed = isClaimed,
    resetsAt = resetsAt?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() },
)
