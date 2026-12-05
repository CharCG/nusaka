package com.nusaka.app.di

import com.nusaka.app.core.storage.PreferencesRepository
import com.nusaka.app.core.storage.PreferencesRepositoryImpl
import com.nusaka.app.core.system.AndroidConnectivityMonitor
import com.nusaka.app.core.system.ConnectivityMonitor
import com.nusaka.app.core.system.ReminderScheduler
import com.nusaka.app.core.system.SpeechPlayer
import com.nusaka.app.core.system.TtsSpeechPlayer
import com.nusaka.app.feature.auth.AuthRepository
import com.nusaka.app.feature.auth.AuthRepositoryImpl
import com.nusaka.app.feature.leaderboard.LeaderboardRepository
import com.nusaka.app.feature.leaderboard.LeaderboardRepositoryImpl
import com.nusaka.app.feature.learning.LearningRepository
import com.nusaka.app.feature.learning.LearningRepositoryImpl
import com.nusaka.app.feature.mission.QuestRepository
import com.nusaka.app.feature.mission.QuestRepositoryImpl
import com.nusaka.app.feature.mission.RewardRepository
import com.nusaka.app.feature.mission.RewardRepositoryImpl
import com.nusaka.app.feature.profile.UserRepository
import com.nusaka.app.feature.profile.UserRepositoryImpl
import com.nusaka.app.feature.shop.ShopRepository
import com.nusaka.app.feature.shop.ShopRepositoryImpl
import com.nusaka.app.feature.story.StoryRepository
import com.nusaka.app.feature.story.StoryRepositoryImpl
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
