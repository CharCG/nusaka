package com.nusaka.app.di

import com.nusaka.app.BuildConfig
import com.nusaka.app.data.audio.TtsStoryNarrator
import com.nusaka.app.data.fake.*
import com.nusaka.app.data.local.StoryLocalStore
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
import javax.inject.Provider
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
    private val fake = BuildConfig.USE_FAKE_DATA

    @Provides @Singleton
    fun auth(f: Provider<FakeAuthRepository>, r: Provider<RemoteAuthRepository>): AuthRepository = if (fake) f.get() else r.get()

    @Provides @Singleton
    fun user(f: Provider<FakeUserRepository>, r: Provider<RemoteUserRepository>): UserRepository = if (fake) f.get() else r.get()

    @Provides @Singleton
    fun learning(f: Provider<FakeLearningRepository>, r: Provider<RemoteLearningRepository>): LearningRepository = if (fake) f.get() else r.get()

    @Provides @Singleton
    fun story(
        f: Provider<FakeStorySource>, r: Provider<RemoteStorySource>,
        local: StoryLocalStore, network: ConnectivityMonitor,
    ): StoryRepository = StoryRepositoryImpl(if (fake) f.get() else r.get(), local, network)

    @Provides @Singleton
    fun connectivity(impl: AndroidConnectivityMonitor): ConnectivityMonitor = impl

    @Provides @Singleton
    fun narrator(impl: TtsStoryNarrator): StoryNarrator = impl

    @Provides @Singleton
    fun reward(f: Provider<FakeRewardRepository>, r: Provider<RemoteRewardRepository>): RewardRepository = if (fake) f.get() else r.get()

    @Provides @Singleton
    fun shop(f: Provider<FakeShopRepository>, r: Provider<RemoteShopRepository>): ShopRepository = if (fake) f.get() else r.get()

    @Provides @Singleton
    fun preferences(impl: PreferencesRepositoryImpl): PreferencesRepository = impl

    @Provides @Singleton
    fun quests(f: Provider<FakeQuestRepository>, r: Provider<RemoteQuestRepository>): QuestRepository = if (fake) f.get() else r.get()

    @Provides @Singleton
    fun reminders(impl: WorkManagerReminderScheduler): ReminderScheduler = impl

    @Provides @Singleton
    fun leaderboard(f: Provider<FakeLeaderboardRepository>, r: Provider<RemoteLeaderboardRepository>): LeaderboardRepository = if (fake) f.get() else r.get()
}
