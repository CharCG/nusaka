package com.nusaka.app.data.repository

import com.nusaka.app.data.local.LearningPrefsStore
import com.nusaka.app.data.local.StoryLocalStore
import com.nusaka.app.data.local.TokenStore
import com.nusaka.app.data.remote.*
import com.nusaka.app.data.remote.dto.*
import com.nusaka.app.domain.model.*
import com.nusaka.app.domain.repository.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

private fun requestId() = UUID.randomUUID().toString()

class RemoteAuthRepository @Inject constructor(
    private val api: ApiService,
    private val tokenStore: TokenStore,
    private val storyLocalStore: StoryLocalStore,
    private val learningPrefsStore: LearningPrefsStore,
    private val reminders: ReminderScheduler,
) : AuthRepository {
    override val isLoggedIn: Flow<Boolean> = tokenStore.token.map { it != null }

    override suspend fun login(email: String, password: String): Result<Unit> =
        safeApiCall({ api.login(LoginRequest(email.trim(), password)) }) { it!! }
            .map { tokenStore.saveTokens(it.accessToken, it.refreshToken); Unit }
            .mapAuthError()

    override suspend fun register(username: String, nickname: String?, email: String, password: String): Result<Unit> =
        safeApiCall({ api.register(RegisterRequest(username.trim(), nickname?.ifBlank { null }, email.trim(), password)) }) { }
            .mapAuthError()
            .fold(onSuccess = { login(email, password) }, onFailure = { Result.failure(it) })

    override suspend fun forgotPassword(email: String): Result<Unit> =
        safeApiCall({ api.forgotPassword(ForgotPasswordRequest(email.trim())) }) { }.mapAuthError()

    override suspend fun resetPassword(token: String, password: String): Result<Unit> =
        safeApiCall({ api.resetPassword(ResetPasswordRequest(token, password)) }) { }.mapAuthError()

    override suspend fun logout() {
        tokenStore.currentRefreshToken()?.let { r -> runCatching { api.logout(RefreshRequest(r)) } }
        storyLocalStore.clearAll()
        learningPrefsStore.disableReminder()
        reminders.disable()
        tokenStore.clearToken()
    }
}

class RemoteUserRepository @Inject constructor(private val api: ApiService) : UserRepository {
    override suspend fun getProfile() = safeApiCall({ api.getProfile() }) { it!!.toDomain() }
    override suspend fun updateProfile(username: String?, nickname: String?) =
        safeApiCall({ api.updateProfile(UpdateProfileRequest(username, nickname)) }) { it!!.toDomain() }
            .mapAuthError()
}

class RemoteLearningRepository @Inject constructor(private val api: ApiService) : LearningRepository {
    override suspend fun getLanguages() =
        safeApiCall({ api.getLanguages() }) { list -> list.orEmpty().map { Language(it.code, it.name) } }

    override suspend fun getPath(languageCode: String) = safeApiCall({ api.getPath(languageCode) }) { it!!.toDomain() }.inIndonesian()

    override suspend fun startLesson(lessonId: String) =
        safeApiCall({ api.startLesson(lessonId, StartLessonRequest(requestId())) }) { d ->
            d!!
            LessonSession(d.attemptId, d.lesson.id, d.lesson.title, d.energy, d.isReplay, d.lesson.exercises.map { it.toDomain() })
        }.inIndonesian()

    override suspend fun finishLesson(attemptId: String, mistakes: Int) =
        safeApiCall({ api.finishLesson(attemptId, FinishLessonRequest(completed = true, mistakes = mistakes)) }) { d ->
            d!!
            LessonResult(d.status == "COMPLETED", d.mistakes, d.isPerfect, d.stats.toDomain(),
                xpEarned = d.rewards.xp, gemsEarned = d.rewards.gems, firstCompletion = d.firstCompletion)
        }.inIndonesian()
}

class RemoteRewardRepository @Inject constructor(private val api: ApiService) : RewardRepository {
    override suspend fun getDailyStatus() = safeApiCall({ api.getDailyStatus() }) { DailyRewardStatus(it!!.isAvailable, it.nextAvailableAt?.let { t -> runCatching { Instant.parse(t) }.getOrNull() }) }
    override suspend fun claimDaily() = safeApiCall({ api.claimDaily() }) { DailyRewardClaim(it!!.rewards.energy, it.rewards.gems) }.inIndonesian()
}

internal fun <T> Result<T>.inIndonesian(): Result<T> = recoverCatching { e ->
    val m = e.message.orEmpty().lowercase()
    throw when {
        "insufficient energy" in m -> InsufficientEnergyException()
        "lesson locked" in m -> Exception("Pelajaran ini masih terkunci")
        "lesson not found" in m -> Exception("Pelajaran tidak ditemukan")
        "no exercises" in m -> Exception("Pelajaran ini belum punya latihan")
        "language not found" in m -> Exception("Bahasa ini belum tersedia")
        "daily reward already claimed" in m -> Exception("Hadiah hari ini sudah diambil. Kembali besok, ya!")
        "already ended" in m -> Exception("Pelajaran ini sudah selesai")
        "request conflict" in m -> Exception("Ada permintaan lain yang sedang diproses. Coba lagi, ya.")
        "insufficient gems" in m -> Exception("Permata tidak cukup")
        "story locked" in m -> Exception("Cerita masih terkunci")
        "story not found" in m -> Exception("Cerita tidak ditemukan")
        "no pages" in m -> Exception("Cerita ini belum punya halaman")
        "user stats not found" in m -> Exception("Data akunmu belum siap. Coba masuk lagi.")
        "too many requests" in m || "throttler" in m -> Exception("Terlalu banyak percobaan. Tunggu sebentar lalu coba lagi.")
        "quest not completed" in m -> Exception("Misi ini belum selesai")
        "quest already claimed" in m -> Exception("Hadiah misi ini sudah diklaim")
        "quest not found" in m -> Exception("Misi tidak ditemukan. Tarik untuk memuat ulang.")
        "not purchasable" in m -> Exception("Item ini tidak bisa dibeli")
        "shop item not found" in m -> Exception("Item tidak ditemukan")
        else -> e
    }
}

class RemoteShopRepository @Inject constructor(private val api: ApiService) : ShopRepository {
    override suspend fun getItems() = safeApiCall({ api.getShopItems() }) { l -> l.orEmpty().map { it.toDomain() } }
    override suspend fun purchase(itemId: String) = safeApiCall({ api.purchase(itemId, PurchaseRequest(requestId())) }) { }.inIndonesian()
}

class RemoteLeaderboardRepository @Inject constructor(private val api: ApiService) : LeaderboardRepository {
    override suspend fun getLeaderboard(page: Int, limit: Int): Result<LeaderboardPage> {
        var meta: PageMetaDto? = null
        return safeApiCall({ api.getLeaderboard(page, limit.coerceIn(1, 100)).also { meta = it.meta } }) { l ->
            l.orEmpty().map { LeaderboardEntry(it.rank, it.userId, it.nickname ?: it.username, it.xp, false, it.username, it.currentStreak) }
        }.map { rows ->
            LeaderboardPage(rows, page, meta?.hasNext ?: (rows.size == limit), meta?.total ?: rows.size)
        }.inIndonesian()
    }

    override suspend fun getMyRank() = safeApiCall({ api.getMyRank() }) { d ->
        LeaderboardEntry(d!!.rank, d.userId, d.nickname ?: d.username, d.xp, isCurrentUser = true, d.username, d.currentStreak)
    }.inIndonesian()
}

class RemoteQuestRepository @Inject constructor(private val api: ApiService) : QuestRepository {
    override suspend fun getQuests() = safeApiCall({ api.getQuests() }) { list -> list.orEmpty().map { it.toDomain() } }
    override suspend fun claim(questId: String) = safeApiCall({ api.claimQuest(questId) }) { }.inIndonesian()
}
