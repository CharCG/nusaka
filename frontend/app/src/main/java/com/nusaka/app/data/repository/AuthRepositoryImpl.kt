package com.nusaka.app.data.repository

import com.nusaka.app.data.local.LearningPreferencesStore
import com.nusaka.app.data.local.StoryLocalStore
import com.nusaka.app.data.local.TokenStore
import com.nusaka.app.data.remote.ApiService
import com.nusaka.app.data.remote.dto.ForgotPasswordRequest
import com.nusaka.app.data.remote.dto.LoginRequest
import com.nusaka.app.data.remote.dto.RefreshRequest
import com.nusaka.app.data.remote.dto.RegisterRequest
import com.nusaka.app.data.remote.dto.ResetPasswordRequest
import com.nusaka.app.data.remote.dto.VerifyResetOtpRequest
import com.nusaka.app.data.remote.mapAuthError
import com.nusaka.app.data.remote.safeApiCall
import com.nusaka.app.domain.model.PasswordResetChallenge
import com.nusaka.app.domain.repository.AuthRepository
import com.nusaka.app.domain.repository.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val api: ApiService,
    private val tokenStore: TokenStore,
    private val storyLocalStore: StoryLocalStore,
    private val learningPrefsStore: LearningPreferencesStore,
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
            .onSuccess { tokenStore.clearToken() }

    override suspend fun logout() {
        tokenStore.currentRefreshToken()?.let { r -> runCatching { api.logout(RefreshRequest(r)) } }
        storyLocalStore.clearAll()
        learningPrefsStore.disableReminder()
        reminders.disable()
        tokenStore.clearToken()
    }
}
