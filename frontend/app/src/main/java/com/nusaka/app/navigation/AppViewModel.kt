package com.nusaka.app.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.*
import com.nusaka.app.feature.auth.AuthRepository
import com.nusaka.app.core.storage.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    auth: AuthRepository,
    private val prefs: PreferencesRepository,
) : ViewModel() {
    val isLoggedIn: StateFlow<Boolean?> = auth.isLoggedIn.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val startDestination: StateFlow<AppRoute?> = combine(prefs.onboardingDone, auth.isLoggedIn) { onboarded, loggedIn ->
        when {
            loggedIn -> AppRoute.Main
            onboarded -> AppRoute.Login
            else -> AppRoute.Onboarding
        }
    }.take(1).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun finishOnboarding() = viewModelScope.launch { prefs.completeOnboarding() }
}
