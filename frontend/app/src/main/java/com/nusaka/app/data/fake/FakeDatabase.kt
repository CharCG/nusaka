package com.nusaka.app.data.fake

import com.nusaka.app.domain.model.*
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FakeDatabase @Inject constructor() {
    var stats = UserStats(xp = 120, energy = 5, gems = 60, currentStreak = 3, longestStreak = 7)
    var streakFreeze = 0
    var username = "pelajar_nusa"
    var nickname: String? = "Pelajar Nusa"
    var email = "pelajar@nusaka.id"
    var lastDailyClaimDay: LocalDate? = null
    val joinedAt: LocalDate = LocalDate.now().minusDays(18)
    var lastStreakDate: LocalDate? = LocalDate.now(ZoneOffset.UTC).minusDays(1)

    val completedLessons = mutableSetOf("lesson-1")
    val unlockedStories = mutableSetOf("story-1", "story-2", "story-3", "story-6", "story-7")
    val completedStories = mutableSetOf("story-3")
    var storiesFinishedToday = 0

    val lessons: Map<String, Pair<String, List<Exercise>>> =
        FakeCourses.lessons.mapValues { (_, l) -> l.title to l.exercises }

    fun languages(): List<Language> = FakeCourses.courses.map { Language(it.code, it.name) }

    fun path(languageCode: String = "jav"): LearningPath {
        val course = FakeCourses.courses.firstOrNull { it.code == languageCode } ?: FakeCourses.courses.first()
        var previousDone = true
        fun summary(l: FakeCourses.FakeLesson, order: Int): LessonSummary {
            val done = l.id in completedLessons
            val unlocked = previousDone || done
            previousDone = done
            return LessonSummary(l.id, l.title, order, l.exercises.size, unlocked, done)
        }
        return LearningPath(
            languageCode = course.code, languageName = course.name,
            units = course.units.map { u ->
                PathUnit(u.id, u.title, u.order, u.chapters.mapIndexed { ci, ch ->
                    Chapter(ch.id, ch.title, ci + 1, ch.lessons.mapIndexed { li, l -> summary(l, li + 1) })
                })
            },
        )
    }

    private fun todayUtc() = LocalDate.now(ZoneOffset.UTC)

    fun reconcileStreak() {
        val last = lastStreakDate ?: return
        if (stats.currentStreak == 0) return
        val elapsed = ChronoUnit.DAYS.between(last, todayUtc())
        if (elapsed <= 1) return
        val missed = (elapsed - 1).toInt()
        val used = minOf(missed, streakFreeze)
        streakFreeze -= used
        if (used == missed) lastStreakDate = todayUtc().minusDays(1) else stats = stats.copy(currentStreak = 0)
    }

    fun recordActivity(xp: Int, lesson: Boolean = false, perfect: Boolean = false, storyId: String? = null) {
        reconcileStreak()
        val today = todayUtc()
        val last = lastStreakDate
        if (last == null || last.isBefore(today)) {
            val streak = stats.currentStreak + 1
            stats = stats.copy(currentStreak = streak, longestStreak = maxOf(stats.longestStreak, streak))
            lastStreakDate = today
        }
        stats = stats.copy(xp = stats.xp + xp)
        val storyCounts = storyId != null && storyQuestDays.add("$storyId@$today")
        if (storyId != null && !storyCounts) return
        recordQuest(buildMap {
            if (lesson) put("LESSONS_COMPLETED", 1)
            if (lesson && perfect) put("PERFECT_LESSONS_COMPLETED", 1)
            if (xp > 0) put("XP_EARNED", xp)
            if (storyCounts) put("STORIES_COMPLETED", 1)
        })
    }

    data class QuestDef(
        val code: String, val period: QuestPeriod, val metric: String, val name: String,
        val target: Int, val xp: Int, val gems: Int, val energy: Int = 0,
    )

    val questPool = listOf(
        QuestDef("DAILY_LESSONS_1", QuestPeriod.DAILY, "LESSONS_COMPLETED", "Selesaikan 1 pelajaran", 1, 10, 5),
        QuestDef("DAILY_LESSONS_2", QuestPeriod.DAILY, "LESSONS_COMPLETED", "Selesaikan 2 pelajaran", 2, 15, 5),
        QuestDef("DAILY_LESSONS_3", QuestPeriod.DAILY, "LESSONS_COMPLETED", "Selesaikan 3 pelajaran", 3, 20, 10),
        QuestDef("DAILY_PERFECT_1", QuestPeriod.DAILY, "PERFECT_LESSONS_COMPLETED", "1 pelajaran tanpa salah", 1, 15, 5),
        QuestDef("DAILY_PERFECT_2", QuestPeriod.DAILY, "PERFECT_LESSONS_COMPLETED", "2 pelajaran tanpa salah", 2, 25, 10),
        QuestDef("DAILY_STORIES_1", QuestPeriod.DAILY, "STORIES_COMPLETED", "Tamatkan 1 cerita rakyat", 1, 10, 5),
        QuestDef("DAILY_XP_20", QuestPeriod.DAILY, "XP_EARNED", "Raih 20 XP", 20, 10, 5),
        QuestDef("DAILY_XP_50", QuestPeriod.DAILY, "XP_EARNED", "Raih 50 XP", 50, 20, 10, 1),
        QuestDef("WEEKLY_LESSONS_5", QuestPeriod.WEEKLY, "LESSONS_COMPLETED", "Selesaikan 5 pelajaran", 5, 30, 15),
        QuestDef("WEEKLY_LESSONS_10", QuestPeriod.WEEKLY, "LESSONS_COMPLETED", "Selesaikan 10 pelajaran", 10, 50, 25, 2),
        QuestDef("WEEKLY_PERFECT_3", QuestPeriod.WEEKLY, "PERFECT_LESSONS_COMPLETED", "3 pelajaran tanpa salah", 3, 40, 20),
        QuestDef("WEEKLY_PERFECT_5", QuestPeriod.WEEKLY, "PERFECT_LESSONS_COMPLETED", "5 pelajaran tanpa salah", 5, 60, 30, 2),
        QuestDef("WEEKLY_STORIES_2", QuestPeriod.WEEKLY, "STORIES_COMPLETED", "Tamatkan 2 cerita rakyat", 2, 30, 15),
        QuestDef("WEEKLY_STORIES_4", QuestPeriod.WEEKLY, "STORIES_COMPLETED", "Tamatkan 4 cerita rakyat", 4, 50, 25, 1),
        QuestDef("WEEKLY_XP_100", QuestPeriod.WEEKLY, "XP_EARNED", "Raih 100 XP", 100, 35, 15),
        QuestDef("WEEKLY_XP_250", QuestPeriod.WEEKLY, "XP_EARNED", "Raih 250 XP", 250, 60, 30, 2),
    )

    val questProgress = mutableMapOf<String, Int>()
    val questClaims = mutableSetOf<String>()
    private val storyQuestDays = mutableSetOf<String>()

    fun periodStart(period: QuestPeriod): LocalDate {
        val day = todayUtc()
        return if (period == QuestPeriod.DAILY) day else day.minusDays((day.dayOfWeek.value - 1).toLong())
    }

    fun periodEnd(period: QuestPeriod): Instant =
        periodStart(period).plusDays(if (period == QuestPeriod.DAILY) 1 else 7).atStartOfDay(ZoneOffset.UTC).toInstant()

    fun assignedQuests(period: QuestPeriod): List<QuestDef> {
        val pool = questPool.filter { it.period == period }
        val limit = if (period == QuestPeriod.DAILY) 3 else 5
        if (pool.size <= limit) return pool
        val seed = "me:${period.name}:${periodStart(period)}T00:00:00.000Z"
        fun rank(q: QuestDef) = MessageDigest.getInstance("SHA-256")
            .digest("$seed:${q.code}".toByteArray()).joinToString("") { "%02x".format(it) }
        val selected = mutableListOf<QuestDef>(); val used = mutableSetOf<String>(); val rest = mutableListOf<QuestDef>()
        for (q in pool.sortedBy(::rank)) {
            if (selected.size < limit && q.metric !in used) { selected += q; used += q.metric } else rest += q
        }
        for (q in rest) { if (selected.size >= limit) break; selected += q }
        return selected.sortedBy { pool.indexOf(it) }
    }

    fun recordQuest(amounts: Map<String, Int>) {
        for (period in QuestPeriod.entries) {
            val start = periodStart(period)
            for (q in assignedQuests(period)) {
                val amount = amounts[q.metric] ?: continue
                if (amount <= 0) continue
                val key = "${q.code}@$start"
                questProgress[key] = (questProgress[key] ?: 0) + amount
            }
        }
    }

    init {
        recordQuest(mapOf("LESSONS_COMPLETED" to 1, "XP_EARNED" to 10))
    }

    fun achievements(): List<Achievement> = listOf(Achievement("FIRST_STEP", "Langkah Pertama", "Membuat akun Nusaka"))

    fun isUnlocked(lessonId: String): Boolean = FakeCourses.courses.any { c ->
        path(c.code).units.flatMap { it.chapters }.flatMap { it.lessons }.any { it.id == lessonId && it.isUnlocked }
    }

    val shopItems = listOf(
        ShopItem("shop-1", "5 Energi", "Tambah 5 energi", ShopItemType.ENERGY, price = 10, amount = 5),
        ShopItem("shop-2", "15 Energi", "Tambah 15 energi", ShopItemType.ENERGY, price = 25, amount = 15),
        ShopItem("shop-3", "30 Energi", "Tambah 30 energi", ShopItemType.ENERGY, price = 45, amount = 30),
        ShopItem("shop-4", "1 Pembeku Beruntun", "Lindungi beruntunmu 1 hari", ShopItemType.STREAK_FREEZE, price = 20, amount = 1),
        ShopItem("shop-5", "3 Pembeku Beruntun", "Lindungi beruntunmu 3 hari", ShopItemType.STREAK_FREEZE, price = 50, amount = 3),
        ShopItem("shop-6", "7 Pembeku Beruntun", "Lindungi beruntunmu 7 hari", ShopItemType.STREAK_FREEZE, price = 100, amount = 7),
    )

    private val learners: List<Triple<String, String, Pair<Int, Int>>> = listOf(
        "Sekar Ayu" to (2480 to 41), "Bima Satria" to (2210 to 27), "Ratna Dewi" to (1975 to 63),
        "Dimas Prasetyo" to (1740 to 12), "Putu Ayu" to (1590 to 9), "Uda Rizal" to (1420 to 33),
        "Nyoman Arta" to (1310 to 0), "Siti Rahma" to (1185 to 18), "Asep Sunandar" to (1050 to 5),
        "Lestari" to (990 to 21), "Yusuf Hakim" to (880 to 2), "Intan Permata" to (815 to 14),
        "Kevin Tan" to (760 to 0), "Wulan Sari" to (700 to 7), "Ahmad Fauzi" to (640 to 3),
        "Nadia Putri" to (585 to 11), "Raka Mahendra" to (530 to 1), "Fitri Handayani" to (480 to 0),
        "Gede Wirawan" to (430 to 6), "Maria Lumban" to (380 to 2), "Teguh Santoso" to (330 to 4),
        "Ayu Lestari" to (290 to 0), "Rudi Hartono" to (250 to 1), "Dewi Kartika" to (215 to 3),
        "Hendra Wijaya" to (180 to 0), "Rina Marlina" to (150 to 2), "Bayu Aji" to (120 to 1),
        "Citra Kirana" to (95 to 0), "Fajar Nugraha" to (70 to 1), "Galih Ramadhan" to (45 to 0),
        "Indah Sari" to (30 to 1), "Joko Susilo" to (15 to 0),
    ).mapIndexed { i, (name, v) -> Triple("u%02d".format(i + 2), name, v) }

    fun leaderboard(): List<LeaderboardEntry> {
        data class Row(val id: String, val name: String, val username: String, val xp: Int, val streak: Int)
        val all = learners.map { (id, name, v) -> Row(id, name, name.lowercase().replace(" ", "_"), v.first, v.second) } +
            Row("me", nickname ?: username, username, stats.xp, stats.currentStreak)
        return all.sortedWith(compareByDescending<Row> { it.xp }.thenBy { it.id }).mapIndexed { i, r ->
            LeaderboardEntry(i + 1, r.id, r.name, r.xp, isCurrentUser = r.id == "me", username = r.username, currentStreak = r.streak)
        }
    }
}
