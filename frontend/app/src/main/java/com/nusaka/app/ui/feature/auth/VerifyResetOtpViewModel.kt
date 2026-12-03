package com.nusaka.app.ui.feature.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.domain.AuthException
import com.nusaka.app.domain.AuthField
import com.nusaka.app.domain.AuthRules
import com.nusaka.app.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VerifyOtpState(
    val otp: String = "",
    val otpError: String? = null,
    val formError: String? = null,
    val status: String? = null,
    val verifying: Boolean = false,
    val resending: Boolean = false,
)

@HiltViewModel
class VerifyResetOtpViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val auth: AuthRepository,
) : ViewModel() {
    val email: String = savedStateHandle.get<String>("email").orEmpty()
    private val initialCooldown: Int = savedStateHandle.get<Int>("cooldown") ?: DEFAULT_COOLDOWN_SECONDS
    var expiresInMinutes by mutableIntStateOf(savedStateHandle.get<Int>("expires") ?: DEFAULT_EXPIRES_MINUTES); private set
    var secondsLeft by mutableIntStateOf(initialCooldown); private set
    var state by mutableStateOf(VerifyOtpState()); private set
    private var timer: Job? = null

    init { startCooldown(initialCooldown) }

    fun onOtpChange(value: String) {
        val digits = value.filter(Char::isDigit).take(AuthRules.OTP_LENGTH)
        state = state.copy(otp = digits, otpError = null, formError = null, status = null)
    }

    fun verify(onVerified: (resetToken: String) -> Unit) {
        if (state.verifying) return
        val error = AuthRules.otpError(state.otp)
        if (error != null) {
            state = state.copy(otpError = error)
            return
        }
        state = state.copy(verifying = true, otpError = null, formError = null, status = null)
        viewModelScope.launch {
            auth.verifyResetOtp(email, state.otp).fold(
                onSuccess = { resetToken ->
                    state = state.copy(verifying = false)
                    onVerified(resetToken)
                },
                onFailure = { err ->
                    val authErr = err as? AuthException
                    state = if (authErr?.field == AuthField.OTP) {
                        state.copy(verifying = false, otpError = authErr.message)
                    } else {
                        state.copy(verifying = false, formError = err.message ?: "Gagal memverifikasi kode OTP.")
                    }
                },
            )
        }
    }

    fun resend() {
        if (state.resending || secondsLeft > 0) return
        state = state.copy(resending = true, otpError = null, formError = null, status = null)
        viewModelScope.launch {
            auth.forgotPassword(email).fold(
                onSuccess = { challenge ->
                    expiresInMinutes = challenge.expiresInMinutes
                    state = state.copy(resending = false, status = "Kode OTP baru sudah dikirim.")
                    startCooldown(challenge.cooldownSeconds)
                },
                onFailure = { err ->
                    state = state.copy(resending = false, formError = err.message ?: "Gagal mengirim ulang kode OTP.")
                },
            )
        }
    }

    private fun startCooldown(seconds: Int) {
        timer?.cancel()
        secondsLeft = seconds.coerceAtLeast(0)
        timer = viewModelScope.launch {
            while (secondsLeft > 0) {
                delay(1000)
                secondsLeft--
            }
        }
    }

    companion object {
        const val DEFAULT_COOLDOWN_SECONDS = 60
        const val DEFAULT_EXPIRES_MINUTES = 10
    }
}
