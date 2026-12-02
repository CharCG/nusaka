package com.nusaka.app.ui.feature.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CheckEmailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val auth: AuthRepository,
) : ViewModel() {
    val email: String = savedStateHandle.get<String>("email").orEmpty()
    var secondsLeft by mutableIntStateOf(COOLDOWN); private set
    var sending by mutableStateOf(false); private set
    var status by mutableStateOf<String?>(null); private set
    private var timer: Job? = null

    init { startCooldown() }

    private fun startCooldown() {
        timer?.cancel()
        secondsLeft = COOLDOWN
        timer = viewModelScope.launch { while (secondsLeft > 0) { delay(1000); secondsLeft-- } }
    }

    fun resend() {
        if (sending || secondsLeft > 0) return
        sending = true
        viewModelScope.launch {
            auth.forgotPassword(email).fold(
                onSuccess = { status = "Tautan baru sudah dikirim."; startCooldown() },
                onFailure = { status = it.message },
            )
            sending = false
        }
    }

    fun noEmailApp() { status = "Tidak ada aplikasi email di HP ini. Buka emailmu lewat browser, ya." }

    companion object { const val COOLDOWN = 60 }
}
