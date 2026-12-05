package com.nusaka.app.core.storage

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val crypto: TokenCrypto,
) {
    private val tokenKey = stringPreferencesKey("access_token")
    private val refreshKey = stringPreferencesKey("refresh_token")
    private val onboardingKey = booleanPreferencesKey("onboarding_done")

    val token: Flow<String?> = context.nusakaDataStore.data.map { it[tokenKey]?.let(crypto::decrypt) }
    val onboardingDone: Flow<Boolean> = context.nusakaDataStore.data.map { it[onboardingKey] ?: false }

    suspend fun currentToken(): String? = token.first()

    suspend fun currentRefreshToken(): String? = context.nusakaDataStore.data.first()[refreshKey]?.let(crypto::decrypt)

    suspend fun saveToken(token: String) = context.nusakaDataStore.edit { it[tokenKey] = crypto.encrypt(token) }

    suspend fun saveTokens(access: String, refresh: String?) = context.nusakaDataStore.edit {
        it[tokenKey] = crypto.encrypt(access)
        if (refresh != null) it[refreshKey] = crypto.encrypt(refresh)
    }

    suspend fun clearToken() = context.nusakaDataStore.edit { it.remove(tokenKey); it.remove(refreshKey) }

    suspend fun setOnboardingDone() = context.nusakaDataStore.edit { it[onboardingKey] = true }
}
