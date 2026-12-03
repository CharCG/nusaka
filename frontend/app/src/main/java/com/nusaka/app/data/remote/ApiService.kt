package com.nusaka.app.data.remote

import com.nusaka.app.data.remote.dto.*
import kotlinx.serialization.json.JsonElement
import retrofit2.http.*

interface ApiService {
    @POST("auth/login") suspend fun login(@Body body: LoginRequest): ApiResponse<TokenDto>
    @POST("auth/logout") suspend fun logout(@Body body: RefreshRequest): ApiResponse<JsonElement>
    @POST("auth/register") suspend fun register(@Body body: RegisterRequest): ApiResponse<JsonElement>
    @POST("auth/forgot-password") suspend fun forgotPassword(@Body body: ForgotPasswordRequest): ApiResponse<ForgotPasswordResponseDto>
    @POST("auth/verify-reset-otp") suspend fun verifyResetOtp(@Body body: VerifyResetOtpRequest): ApiResponse<VerifyResetOtpResponseDto>
    @POST("auth/reset-password") suspend fun resetPassword(@Body body: ResetPasswordRequest): ApiResponse<JsonElement>

    @GET("users/me") suspend fun getProfile(): ApiResponse<UserDto>
    @PATCH("users/me") suspend fun updateProfile(@Body body: UpdateProfileRequest): ApiResponse<UserDto>

    @GET("quests") suspend fun getQuests(): ApiResponse<List<QuestDto>>
    @POST("quests/{id}/claim") suspend fun claimQuest(@Path("id") id: String): ApiResponse<JsonElement>

    @GET("languages") suspend fun getLanguages(): ApiResponse<List<LanguageDto>>
    @GET("languages/{code}/path") suspend fun getPath(@Path("code") code: String): ApiResponse<PathDto>
    @POST("lessons/{id}/start") suspend fun startLesson(@Path("id") id: String, @Body body: StartLessonRequest): ApiResponse<StartLessonDto>
    @POST("lessons/attempts/{id}/finish") suspend fun finishLesson(@Path("id") id: String, @Body body: FinishLessonRequest): ApiResponse<FinishLessonDto>

    @GET("stories") suspend fun getStories(@Query("limit") limit: Int = 100): ApiResponse<List<StoryDto>>
    @GET("stories/{id}/pages") suspend fun getStoryPages(@Path("id") id: String): ApiResponse<StoryPagesDto>
    @POST("stories/{id}/unlock") suspend fun unlockStory(@Path("id") id: String): ApiResponse<JsonElement>
    @POST("stories/{id}/complete") suspend fun completeStory(@Path("id") id: String): ApiResponse<CompleteStoryDto>

    @GET("rewards/daily") suspend fun getDailyStatus(): ApiResponse<DailyStatusDto>
    @POST("rewards/daily/claim") suspend fun claimDaily(): ApiResponse<DailyClaimDto>

    @GET("shop/items") suspend fun getShopItems(): ApiResponse<List<ShopItemDto>>
    @POST("shop/items/{id}/purchase") suspend fun purchase(@Path("id") id: String, @Body body: PurchaseRequest): ApiResponse<JsonElement>

    @GET("leaderboard/me") suspend fun getMyRank(): ApiResponse<MyRankDto>
    @GET("leaderboard") suspend fun getLeaderboard(@Query("page") page: Int, @Query("limit") limit: Int): ApiResponse<List<LeaderboardEntryDto>>
}
