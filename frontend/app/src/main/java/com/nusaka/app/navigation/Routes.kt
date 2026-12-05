package com.nusaka.app.navigation

import com.nusaka.app.core.model.PasswordResetChallenge
import kotlinx.serialization.Serializable

sealed interface AppRoute {
    @Serializable data object Splash : AppRoute
    @Serializable data object Onboarding : AppRoute
    @Serializable data object Setup : AppRoute
    @Serializable data object Login : AppRoute
    @Serializable data object Register : AppRoute
    @Serializable data object ForgotPassword : AppRoute
    @Serializable data class VerifyResetOtp(
        val email: String,
        val cooldown: Int = PasswordResetChallenge.DEFAULT_COOLDOWN_SECONDS,
        val expires: Int = PasswordResetChallenge.DEFAULT_EXPIRES_MINUTES,
    ) : AppRoute
    @Serializable data class ResetPassword(val token: String) : AppRoute
    @Serializable data object Main : AppRoute
    @Serializable data class Lesson(val lessonId: String) : AppRoute
    @Serializable data class Story(val storyId: String, val page: Int = -1, val finish: Boolean = false) : AppRoute
    @Serializable data object StoryDownloads : AppRoute
    @Serializable data object Shop : AppRoute
    @Serializable data object Settings : AppRoute
}
