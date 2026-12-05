package com.nusaka.app.feature.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.nusaka.app.core.model.AuthException
import com.nusaka.app.core.model.AuthField
import com.nusaka.app.core.model.AuthRules
import com.nusaka.app.feature.auth.AuthRepository
import com.nusaka.app.navigation.AppRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ResetStep { Form, TokenExpired, Done }

data class ResetState(
    val password: String = "",
    val confirm: String = "",
    val passwordError: String? = null,
    val confirmError: String? = null,
    val formError: String? = null,
    val attempt: Int = 0,
    val loading: Boolean = false,
    val step: ResetStep = ResetStep.Form,
)

@HiltViewModel
class ResetPasswordViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val auth: AuthRepository,
) : ViewModel() {
    private val token: String = savedStateHandle.toRoute<AppRoute.ResetPassword>().token
    var state by mutableStateOf(ResetState(step = if (token.isBlank()) ResetStep.TokenExpired else ResetStep.Form)); private set

    fun onPassword(v: String) { state = state.copy(password = v, passwordError = null, formError = null) }
    fun onConfirm(v: String) { state = state.copy(confirm = v, confirmError = null, formError = null) }
    fun blurPassword() {
        if (state.password.isNotEmpty()) state = state.copy(passwordError = AuthRules.newPasswordError(state.password))
    }

    private fun confirmError() = when {
        state.confirm.isEmpty() -> "Ulangi kata sandi barumu"
        state.confirm != state.password -> "Kata sandi belum sama"
        else -> null
    }

    fun submit() {
        if (state.loading) return
        val p = AuthRules.newPasswordError(state.password)
        val c = confirmError()
        if (p != null || c != null) { state = state.copy(passwordError = p, confirmError = c, attempt = state.attempt + 1); return }
        state = state.copy(loading = true, formError = null)
        viewModelScope.launch {
            auth.resetPassword(token, state.password).fold(
                onSuccess = { state = state.copy(loading = false, step = ResetStep.Done) },
                onFailure = {
                    val e = it as? AuthException
                    state = when (e?.field) {
                        AuthField.TOKEN -> state.copy(loading = false, step = ResetStep.TokenExpired)
                        AuthField.PASSWORD -> state.copy(loading = false, passwordError = e.message, attempt = state.attempt + 1)
                        else -> state.copy(loading = false, formError = it.message, attempt = state.attempt + 1)
                    }
                },
            )
        }
    }
}
