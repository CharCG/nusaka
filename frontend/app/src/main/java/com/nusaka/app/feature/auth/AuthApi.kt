package com.nusaka.app.feature.auth

import com.nusaka.app.core.model.PasswordResetChallenge
import com.nusaka.app.core.network.ApiResponse
import com.nusaka.app.core.network.RefreshRequest
import com.nusaka.app.core.network.TokenDto
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApi {
    @POST("auth/login") suspend fun login(@Body body: LoginRequest): ApiResponse<TokenDto>
    @POST("auth/logout") suspend fun logout(@Body body: RefreshRequest): ApiResponse<JsonElement>
    @POST("auth/register") suspend fun register(@Body body: RegisterRequest): ApiResponse<JsonElement>
    @POST("auth/forgot-password") suspend fun forgotPassword(@Body body: ForgotPasswordRequest): ApiResponse<ForgotPasswordResponseDto>
    @POST("auth/verify-reset-otp") suspend fun verifyResetOtp(@Body body: VerifyResetOtpRequest): ApiResponse<VerifyResetOtpResponseDto>
    @POST("auth/reset-password") suspend fun resetPassword(@Body body: ResetPasswordRequest): ApiResponse<JsonElement>
}

@Serializable data class LoginRequest(val email: String, val password: String)
@Serializable data class RegisterRequest(val username: String, val nickname: String? = null, val email: String, val password: String)
@Serializable data class ForgotPasswordRequest(val email: String)
@Serializable data class ForgotPasswordResponseDto(
    val cooldownSeconds: Int = PasswordResetChallenge.DEFAULT_COOLDOWN_SECONDS,
    val expiresInMinutes: Int = PasswordResetChallenge.DEFAULT_EXPIRES_MINUTES,
)
@Serializable data class VerifyResetOtpRequest(val email: String, val otp: String)
@Serializable data class VerifyResetOtpResponseDto(val resetToken: String)
@Serializable data class ResetPasswordRequest(val token: String, val password: String)
