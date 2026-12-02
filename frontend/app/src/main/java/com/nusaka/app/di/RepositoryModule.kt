package com.nusaka.app.di

import com.nusaka.app.data.audio.TtsSpeechPlayer
import com.nusaka.app.data.repository.AuthRepositoryImpl
import com.nusaka.app.data.repository.LeaderboardRepositoryImpl
import com.nusaka.app.data.repository.LearningRepositoryImpl
import com.nusaka.app.data.repository.PreferencesRepositoryImpl
import com.nusaka.app.data.repository.QuestRepositoryImpl
import com.nusaka.app.data.repository.RewardRepositoryImpl
import com.nusaka.app.data.repository.ShopRepositoryImpl
import com.nusaka.app.data.repository.StoryRepositoryImpl
import com.nusaka.app.data.repository.UserRepositoryImpl
import com.nusaka.app.data.system.AndroidConnectivityMonitor
import com.nusaka.app.domain.repository.AuthRepository
import com.nusaka.app.domain.repository.ConnectivityMonitor
import com.nusaka.app.domain.repository.LeaderboardRepository
import com.nusaka.app.domain.repository.LearningRepository
import com.nusaka.app.domain.repository.PreferencesRepository
import com.nusaka.app.domain.repository.QuestRepository
import com.nusaka.app.domain.repository.ReminderScheduler
import com.nusaka.app.domain.repository.RewardRepository
import com.nusaka.app.domain.repository.ShopRepository
import com.nusaka.app.domain.repository.SpeechPlayer
import com.nusaka.app.domain.repository.StoryRepository
import com.nusaka.app.domain.repository.UserRepository
import com.nusaka.app.worker.WorkManagerReminderScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface RepositoryModule {
    @Binds @Singleton fun bindAuth(impl: AuthRepositoryImpl): AuthRepository
    @Binds @Singleton fun bindUser(impl: UserRepositoryImpl): UserRepository
    @Binds @Singleton fun bindLearning(impl: LearningRepositoryImpl): LearningRepository
    @Binds @Singleton fun bindStory(impl: StoryRepositoryImpl): StoryRepository
    @Binds @Singleton fun bindConnectivity(impl: AndroidConnectivityMonitor): ConnectivityMonitor
    @Binds @Singleton fun bindSpeech(impl: TtsSpeechPlayer): SpeechPlayer
    @Binds @Singleton fun bindReward(impl: RewardRepositoryImpl): RewardRepository
    @Binds @Singleton fun bindShop(impl: ShopRepositoryImpl): ShopRepository
    @Binds @Singleton fun bindPreferences(impl: PreferencesRepositoryImpl): PreferencesRepository
    @Binds @Singleton fun bindQuests(impl: QuestRepositoryImpl): QuestRepository
    @Binds @Singleton fun bindReminders(impl: WorkManagerReminderScheduler): ReminderScheduler
    @Binds @Singleton fun bindLeaderboard(impl: LeaderboardRepositoryImpl): LeaderboardRepository
}
