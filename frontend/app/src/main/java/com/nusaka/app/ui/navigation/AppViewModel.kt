package com.nusaka.app.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.*
import com.nusaka.app.domain.repository.AuthRepository
import com.nusaka.app.domain.repository.PreferencesRepository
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

    val startDestination: StateFlow<String?> = combine(prefs.onboardingDone, auth.isLoggedIn) { onboarded, loggedIn ->
        when {
            loggedIn -> Routes.MAIN
            onboarded -> Routes.LOGIN
            else -> Routes.ONBOARDING
        }
    }.take(1).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun finishOnboarding() = viewModelScope.launch { prefs.completeOnboarding() }
}
