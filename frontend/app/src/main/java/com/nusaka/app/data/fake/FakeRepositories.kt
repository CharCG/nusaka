package com.nusaka.app.data.fake

import com.nusaka.app.data.local.LearningPrefsStore
import com.nusaka.app.data.local.StoryLocalStore
import com.nusaka.app.data.local.TokenStore
import com.nusaka.app.domain.AuthException
import com.nusaka.app.domain.AuthField
import com.nusaka.app.domain.AuthRules
import com.nusaka.app.domain.model.*
import com.nusaka.app.domain.repository.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.ZoneOffset
import javax.inject.Inject
import javax.inject.Singleton

private suspend fun fakeNetwork() = delay(400)

class FakeAuthRepository @Inject constructor(
    private val tokenStore: TokenStore,
    private val storyLocalStore: StoryLocalStore,
    private val learningPrefsStore: LearningPrefsStore,
    private val reminders: ReminderScheduler,
) : AuthRepository {
    override val isLoggedIn: Flow<Boolean> = tokenStore.token.map { it != null }

    override suspend fun login(email: String, password: String): Result<Unit> {
        fakeNetwork()
        if (password.length < 8) return Result.failure(AuthException("Email atau kata sandi salah. Coba lagi."))
        tokenStore.saveToken("fake-token")
        return Result.success(Unit)
    }

    override suspend fun register(username: String, nickname: String?, email: String, password: String): Result<Unit> {
        fakeNetwork()
        if (username.trim().lowercase() == "budi") return Result.failure(AuthException(
            "Nama pengguna ini sudah dipakai",
            AuthField.USERNAME,
        ))
        if (email.trim().lowercase() == "budi@email.com") return Result.failure(AuthException(
            "Email ini sudah terdaftar. Coba masuk.",
            AuthField.EMAIL,
        ))
        tokenStore.saveToken("fake-token")
        return Result.success(Unit)
    }

    override suspend fun forgotPassword(email: String): Result<Unit> { fakeNetwork(); return Result.success(Unit) }

    override suspend fun resetPassword(token: String, password: String): Result<Unit> {
        fakeNetwork()
        if (token == "expired") return Result.failure(AuthException(
            "Tautan ini sudah kedaluwarsa atau sudah dipakai. Minta tautan baru.",
            AuthField.TOKEN,
        ))
        return Result.success(Unit)
    }

    override suspend fun logout() {
        storyLocalStore.clearAll()
        learningPrefsStore.disableReminder()
        reminders.disable()
        tokenStore.clearToken()
    }
}

class FakeUserRepository @Inject constructor(private val db: FakeDatabase) : UserRepository {
    private fun user() = User(
        "me", db.username, db.nickname, db.email, db.stats, db.streakFreeze,
        db.achievements(),
        joinedAt = db.joinedAt,
    )

    override suspend fun getProfile(): Result<User> { fakeNetwork(); db.reconcileStreak(); return Result.success(user()) }

    override suspend fun updateProfile(username: String?, nickname: String?): Result<User> {
        fakeNetwork()
        username?.trim()?.lowercase()?.let { u ->
            AuthRules.usernameError(u)?.let {
                return Result.failure(AuthException(it, AuthField.USERNAME))
            }
            if (u != db.username && u == "budi") {
                return Result.failure(AuthException("Nama pengguna ini sudah dipakai", AuthField.USERNAME))
            }
        }
        if (nickname != null && nickname.trim().length !in 1..50) return Result.failure(Exception("Nama panggilan 1–50 karakter"))
        username?.let { db.username = it.trim().lowercase() }
        nickname?.let { db.nickname = it.trim() }
        return Result.success(user())
    }
}

class FakeLearningRepository @Inject constructor(private val db: FakeDatabase) : LearningRepository {
    override suspend fun getLanguages() = Result.success(db.languages())

    override suspend fun getPath(languageCode: String): Result<LearningPath> { fakeNetwork(); return Result.success(db.path(languageCode)) }

    override suspend fun startLesson(lessonId: String): Result<LessonSession> {
        fakeNetwork()
        val (title, exercises) = db.lessons[lessonId] ?: return Result.failure(Exception("Pelajaran tidak ditemukan"))
        val replay = lessonId in db.completedLessons
        if (!replay && !db.isUnlocked(lessonId)) return Result.failure(Exception("Pelajaran ini masih terkunci"))
        if (db.stats.energy < 1) return Result.failure(InsufficientEnergyException())
        db.stats = db.stats.copy(energy = db.stats.energy - 1)
        return Result.success(LessonSession("attempt-$lessonId", lessonId, title, db.stats.energy, replay, exercises))
    }

    override suspend fun finishLesson(attemptId: String, mistakes: Int): Result<LessonResult> {
        fakeNetwork()
        val lessonId = attemptId.removePrefix("attempt-")
        if (lessonId !in db.lessons) return Result.failure(Exception("Pelajaran tidak ditemukan"))
        val first = db.completedLessons.add(lessonId)
        val xp = if (first) 10 + if (mistakes == 0) 5 else 0 else 0
        val gems = if (first) 5 else 0
        db.stats = db.stats.copy(gems = db.stats.gems + gems)
        db.recordActivity(xp, lesson = true, perfect = mistakes == 0)
        return Result.success(LessonResult(true, mistakes, mistakes == 0, db.stats, xp, gems, first))
    }
}

class FakeRewardRepository @Inject constructor(private val db: FakeDatabase) : RewardRepository {
    private fun todayUtc() = LocalDate.now(ZoneOffset.UTC)
    private fun claimedToday() = db.lastDailyClaimDay?.let { !it.isBefore(todayUtc()) } ?: false

    override suspend fun getDailyStatus() = Result.success(
        DailyRewardStatus(
            isAvailable = !claimedToday(),
            nextAvailableAt = if (claimedToday()) todayUtc().plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant() else null,
        ),
    )

    override suspend fun claimDaily(): Result<DailyRewardClaim> {
        fakeNetwork()
        if (claimedToday()) return Result.failure(Exception("Hadiah hari ini sudah diambil"))
        val gems = (1..5).random()
        db.lastDailyClaimDay = todayUtc()
        db.stats = db.stats.copy(energy = db.stats.energy + 5, gems = db.stats.gems + gems)
        return Result.success(DailyRewardClaim(5, gems))
    }
}

class FakeShopRepository @Inject constructor(private val db: FakeDatabase) : ShopRepository {
    override suspend fun getItems(): Result<List<ShopItem>> { fakeNetwork(); return Result.success(db.shopItems) }

    override suspend fun purchase(itemId: String): Result<Unit> {
        fakeNetwork()
        val item = db.shopItems.find { it.id == itemId } ?: return Result.failure(Exception("Item tidak ditemukan"))
        if (db.stats.gems < item.price) return Result.failure(Exception("Permata tidak cukup"))
        db.stats = db.stats.copy(gems = db.stats.gems - item.price)
        when (item.type) {
            ShopItemType.ENERGY -> db.stats = db.stats.copy(energy = db.stats.energy + item.amount)
            ShopItemType.GEMS -> db.stats = db.stats.copy(gems = db.stats.gems + item.amount)
            ShopItemType.STREAK_FREEZE -> db.streakFreeze += item.amount
        }
        return Result.success(Unit)
    }
}

class FakeLeaderboardRepository @Inject constructor(private val db: FakeDatabase) : LeaderboardRepository {
    override suspend fun getLeaderboard(page: Int, limit: Int): Result<LeaderboardPage> {
        fakeNetwork()
        val all = db.leaderboard()
        val size = limit.coerceIn(1, 100)
        val from = (page.coerceAtLeast(1) - 1) * size
        val items = all.drop(from).take(size)
        return Result.success(LeaderboardPage(items, page, from + items.size < all.size, all.size))
    }
    override suspend fun getMyRank(): Result<LeaderboardEntry> = Result.success(db.leaderboard().first { it.isCurrentUser })
}

@Singleton
class FakeQuestRepository @Inject constructor(private val db: FakeDatabase) : QuestRepository {
    private fun all(): List<Quest> = listOf(QuestPeriod.DAILY, QuestPeriod.WEEKLY).flatMap { period ->
        val start = db.periodStart(period)
        val ends = db.periodEnd(period).toEpochMilli()
        db.assignedQuests(period).map { d ->
            val key = "${d.code}@$start"
            val progress = minOf(db.questProgress[key] ?: 0, d.target)
            Quest(
                d.code,
                d.code,
                d.name,
                null,
                period,
                d.target,
                progress,
                d.xp,
                d.gems,
                d.energy,
                progress >= d.target,
                key in db.questClaims,
                ends,
            )
        }
    }

    override suspend fun getQuests(): Result<List<Quest>> { fakeNetwork(); return Result.success(all()) }

    override suspend fun claim(questId: String): Result<Unit> {
        fakeNetwork()
        val quest = all().firstOrNull { it.id == questId } ?: return Result.failure(Exception("Misi tidak ditemukan"))
        if (!quest.isCompleted) return Result.failure(Exception("Misi belum selesai"))
        if (!db.questClaims.add("${quest.code}@${db.periodStart(quest.period)}")) return Result.failure(Exception("Hadiah sudah diklaim"))
        db.stats = db.stats.copy(
            xp = db.stats.xp + quest.rewardXp,
            gems = db.stats.gems + quest.rewardGems,
            energy = db.stats.energy + quest.rewardEnergy,
        )
        return Result.success(Unit)
    }
}
