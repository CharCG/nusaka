package com.nusaka.app.di

import com.nusaka.app.BuildConfig
import com.nusaka.app.data.audio.TtsStoryNarrator
import com.nusaka.app.data.remote.ApiService
import com.nusaka.app.data.remote.AuthInterceptor
import com.nusaka.app.data.remote.TokenAuthenticator
import com.nusaka.app.data.repository.*
import com.nusaka.app.data.system.AndroidConnectivityMonitor
import com.nusaka.app.domain.repository.*
import com.nusaka.app.worker.WorkManagerReminderScheduler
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
    fun provideApi(client: OkHttpClient, json: Json): ApiService = Retrofit.Builder()
        .baseUrl(BuildConfig.BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(ApiService::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {
    @Provides @Singleton fun auth(impl: RemoteAuthRepository): AuthRepository = impl
    @Provides @Singleton fun user(impl: RemoteUserRepository): UserRepository = impl
    @Provides @Singleton fun learning(impl: RemoteLearningRepository): LearningRepository = impl
    @Provides @Singleton fun story(impl: StoryRepositoryImpl): StoryRepository = impl
    @Provides @Singleton fun connectivity(impl: AndroidConnectivityMonitor): ConnectivityMonitor = impl
    @Provides @Singleton fun narrator(impl: TtsStoryNarrator): StoryNarrator = impl
    @Provides @Singleton fun reward(impl: RemoteRewardRepository): RewardRepository = impl
    @Provides @Singleton fun shop(impl: RemoteShopRepository): ShopRepository = impl
    @Provides @Singleton fun preferences(impl: PreferencesRepositoryImpl): PreferencesRepository = impl
    @Provides @Singleton fun quests(impl: RemoteQuestRepository): QuestRepository = impl
    @Provides @Singleton fun reminders(impl: WorkManagerReminderScheduler): ReminderScheduler = impl
    @Provides @Singleton fun leaderboard(impl: RemoteLeaderboardRepository): LeaderboardRepository = impl
}
