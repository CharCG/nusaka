package com.nusaka.app.data.repository

import com.nusaka.app.data.local.LearningPreferencesStore
import com.nusaka.app.data.local.TokenStore
import com.nusaka.app.domain.model.LearningPreferences
import com.nusaka.app.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    private val store: LearningPreferencesStore,
    private val tokenStore: TokenStore,
) : PreferencesRepository {
    override val preferences: Flow<LearningPreferences> = store.preferences

    override suspend fun current() = store.current()

    override val onboardingDone: Flow<Boolean> = tokenStore.onboardingDone

    override suspend fun completeOnboarding() { tokenStore.setOnboardingDone() }

    override suspend fun save(prefs: LearningPreferences) { store.save(prefs) }
}
