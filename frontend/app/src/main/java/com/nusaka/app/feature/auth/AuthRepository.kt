package com.nusaka.app.feature.auth

import com.nusaka.app.core.model.PasswordResetChallenge
import com.nusaka.app.core.network.RefreshRequest
import com.nusaka.app.core.network.mapAuthError
import com.nusaka.app.core.network.safeApiCall
import com.nusaka.app.core.storage.LearningPreferencesStore
import com.nusaka.app.core.storage.TokenStore
import com.nusaka.app.core.system.ReminderScheduler
import com.nusaka.app.feature.profile.UserRepository
import com.nusaka.app.feature.story.StoryLocalStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

interface AuthRepository {
    val isLoggedIn: Flow<Boolean>
    suspend fun login(email: String, password: String): Result<Unit>
    suspend fun register(username: String, nickname: String?, email: String, password: String): Result<Unit>
    suspend fun forgotPassword(email: String): Result<PasswordResetChallenge>
    suspend fun verifyResetOtp(email: String, otp: String): Result<String>
    suspend fun resetPassword(token: String, password: String): Result<Unit>
    suspend fun logout()
}

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val api: AuthApi,
    private val tokenStore: TokenStore,
    private val storyLocalStore: StoryLocalStore,
    private val learningPrefsStore: LearningPreferencesStore,
    private val reminders: ReminderScheduler,
    private val users: UserRepository,
) : AuthRepository {
    override val isLoggedIn: Flow<Boolean> = tokenStore.token.map { it != null }

    override suspend fun login(email: String, password: String): Result<Unit> =
        safeApiCall({ api.login(LoginRequest(email.trim(), password)) }) { it!! }
            .map { users.clear(); tokenStore.saveTokens(it.accessToken, it.refreshToken); Unit }
            .mapAuthError()

    override suspend fun register(username: String, nickname: String?, email: String, password: String): Result<Unit> =
        safeApiCall({ api.register(RegisterRequest(username.trim(), nickname?.ifBlank { null }, email.trim(), password)) }) { }
            .mapAuthError()
            .fold(onSuccess = { login(email, password) }, onFailure = { Result.failure(it) })

    override suspend fun forgotPassword(email: String): Result<PasswordResetChallenge> =
        safeApiCall({ api.forgotPassword(ForgotPasswordRequest(email.trim())) }) { dto ->
            PasswordResetChallenge(
                cooldownSeconds = dto?.cooldownSeconds ?: PasswordResetChallenge.DEFAULT_COOLDOWN_SECONDS,
                expiresInMinutes = dto?.expiresInMinutes ?: PasswordResetChallenge.DEFAULT_EXPIRES_MINUTES,
            )
        }.mapAuthError()

    override suspend fun verifyResetOtp(email: String, otp: String): Result<String> =
        safeApiCall({ api.verifyResetOtp(VerifyResetOtpRequest(email.trim(), otp.trim())) }) { it!!.resetToken }
            .mapAuthError()

    override suspend fun resetPassword(token: String, password: String): Result<Unit> =
        safeApiCall({ api.resetPassword(ResetPasswordRequest(token, password)) }) { }
            .mapAuthError()
            .onSuccess { tokenStore.clearToken(); users.clear() }

    override suspend fun logout() {
        tokenStore.currentRefreshToken()?.let { r -> runCatching { api.logout(RefreshRequest(r)) } }
        storyLocalStore.clearAll()
        learningPrefsStore.disableReminder()
        reminders.disable()
        tokenStore.clearToken()
        users.clear()
    }
}
