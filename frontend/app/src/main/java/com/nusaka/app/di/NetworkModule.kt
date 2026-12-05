package com.nusaka.app.di

import com.nusaka.app.BuildConfig
import com.nusaka.app.core.network.AuthInterceptor
import com.nusaka.app.core.network.TokenAuthenticator
import com.nusaka.app.feature.auth.AuthApi
import com.nusaka.app.feature.leaderboard.LeaderboardApi
import com.nusaka.app.feature.learning.LearningApi
import com.nusaka.app.feature.mission.MissionApi
import com.nusaka.app.feature.profile.UserApi
import com.nusaka.app.feature.shop.ShopApi
import com.nusaka.app.feature.story.StoryApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides @Singleton
    fun provideJson() = Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true }

    @Provides @Singleton
    fun provideOkHttp(authInterceptor: AuthInterceptor, authenticator: TokenAuthenticator): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .authenticator(authenticator)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
        })
        .build()

    @Provides @Singleton
    fun provideRetrofit(client: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides @Singleton fun provideAuthApi(r: Retrofit): AuthApi = r.create(AuthApi::class.java)
    @Provides @Singleton fun provideLearningApi(r: Retrofit): LearningApi = r.create(LearningApi::class.java)
    @Provides @Singleton fun provideStoryApi(r: Retrofit): StoryApi = r.create(StoryApi::class.java)
    @Provides @Singleton fun provideMissionApi(r: Retrofit): MissionApi = r.create(MissionApi::class.java)
    @Provides @Singleton fun provideShopApi(r: Retrofit): ShopApi = r.create(ShopApi::class.java)
    @Provides @Singleton fun provideLeaderboardApi(r: Retrofit): LeaderboardApi = r.create(LeaderboardApi::class.java)
    @Provides @Singleton fun provideUserApi(r: Retrofit): UserApi = r.create(UserApi::class.java)
}
