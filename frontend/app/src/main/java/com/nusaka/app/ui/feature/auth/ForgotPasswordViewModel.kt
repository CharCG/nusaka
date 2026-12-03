package com.nusaka.app.ui.feature.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.domain.AuthField
import com.nusaka.app.domain.AuthRules
import com.nusaka.app.domain.model.PasswordResetChallenge
import com.nusaka.app.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ForgotState(val email: String = "", val errors: FormErrors = FormErrors(), val loading: Boolean = false)

@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(private val auth: AuthRepository) : ViewModel() {
    var state by mutableStateOf(ForgotState()); private set

    fun onEmail(v: String) { state = state.copy(email = v, errors = state.errors.clear(AuthField.EMAIL)) }
    fun blurEmail() {
        if (state.email.isNotBlank()) state = state.copy(errors = state.errors.set(AuthField.EMAIL, AuthRules.emailError(state.email)))
    }

    fun submit(onSent: (email: String, challenge: PasswordResetChallenge) -> Unit) {
        if (state.loading) return
        val errors = state.errors.set(AuthField.EMAIL, AuthRules.emailError(state.email))
        if (errors.hasAny) { state = state.copy(errors = errors.copy(attempt = errors.attempt + 1)); return }
        state = state.copy(loading = true, errors = errors.copy(form = null))
        viewModelScope.launch {
            auth.forgotPassword(state.email).fold(
                onSuccess = { challenge -> state = state.copy(loading = false); onSent(state.email.trim(), challenge) },
                onFailure = { state = state.copy(loading = false, errors = state.errors.withServerError(it)) },
            )
        }
    }
}
