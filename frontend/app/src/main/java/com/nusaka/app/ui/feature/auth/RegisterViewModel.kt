package com.nusaka.app.ui.feature.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.domain.AuthField
import com.nusaka.app.domain.AuthRules
import com.nusaka.app.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RegisterState(
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val errors: FormErrors = FormErrors(),
    val loading: Boolean = false,
)

@HiltViewModel
class RegisterViewModel @Inject constructor(private val auth: AuthRepository) : ViewModel() {
    var state by mutableStateOf(RegisterState()); private set

    fun onUsername(v: String) { state = state.copy(username = v.replace(" ", ""), errors = state.errors.clear(AuthField.USERNAME)) }
    fun onEmail(v: String) { state = state.copy(email = v, errors = state.errors.clear(AuthField.EMAIL)) }
    fun onPassword(v: String) { state = state.copy(password = v, errors = state.errors.clear(AuthField.PASSWORD)) }

    fun blurUsername() {
        if (state.username.isNotBlank()) state = state.copy(errors = state.errors.set(
            AuthField.USERNAME,
            AuthRules.usernameError(state.username),
        ))
    }
    fun blurEmail() {
        if (state.email.isNotBlank()) state = state.copy(errors = state.errors.set(AuthField.EMAIL, AuthRules.emailError(state.email)))
    }
    fun blurPassword() {
        if (state.password.isNotEmpty()) state = state.copy(errors = state.errors.set(
            AuthField.PASSWORD,
            AuthRules.newPasswordError(state.password),
        ))
    }

    fun submit(onSuccess: () -> Unit) {
        if (state.loading) return
        val errors = state.errors
            .set(AuthField.USERNAME, AuthRules.usernameError(state.username))
            .set(AuthField.EMAIL, AuthRules.emailError(state.email))
            .set(AuthField.PASSWORD, AuthRules.newPasswordError(state.password))
        if (errors.hasAny) { state = state.copy(errors = errors.copy(attempt = errors.attempt + 1)); return }
        state = state.copy(loading = true, errors = errors.copy(form = null))
        viewModelScope.launch {
            auth.register(state.username.trim().lowercase(), null, state.email, state.password).fold(
                onSuccess = { state = state.copy(loading = false); onSuccess() },
                onFailure = { state = state.copy(loading = false, errors = state.errors.withServerError(it)) },
            )
        }
    }
}
