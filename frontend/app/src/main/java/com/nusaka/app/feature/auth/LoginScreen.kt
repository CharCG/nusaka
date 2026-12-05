package com.nusaka.app.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import com.nusaka.app.core.model.AuthField
import com.nusaka.app.core.ui.common.GaruAction
import com.nusaka.app.core.ui.common.GaruAnimated
import com.nusaka.app.core.ui.common.NusakaButton
import com.nusaka.app.core.ui.common.NusakaIcons
import com.nusaka.app.core.ui.common.NusakaTextField

@Composable
fun LoginScreen(
    onLoggedIn: () -> Unit,
    onGoRegister: () -> Unit,
    onForgotPassword: () -> Unit,
    onBack: (() -> Unit)? = null,
    vm: LoginViewModel = hiltViewModel(),
) {
    val s = vm.state
    val email = remember { FocusRequester() }
    val password = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    FocusFirstError(s.errors.attempt, (s.errors[AuthField.EMAIL] != null) to email, (s.errors[AuthField.PASSWORD] != null) to password)
    val submit = { focus.clearFocus(); vm.submit(onLoggedIn) }

    AuthHeroScaffold(
        title = "Masuk",
        greeting = "Halo! Siap belajar lagi?",
        onBack = onBack,
        mascot = { GaruAnimated(it, playOnStart = GaruAction.Wave, tapAction = GaruAction.Wave) },
    ) {
        FormErrorBanner(s.errors.form)
        NusakaTextField(
            "Email", s.email, vm::onEmail, placeholder = "Masukkan email", error = s.errors[AuthField.EMAIL],
            leadingIcon = NusakaIcons.Mail, keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next, onImeAction = { password.requestFocus() },
            focusRequester = email, onFocusLost = vm::blurEmail,
        )
        NusakaTextField(
            "Kata sandi", s.password, vm::onPassword, placeholder = "Masukkan kata sandi", error = s.errors[AuthField.PASSWORD],
            leadingIcon = NusakaIcons.Lock, isPassword = true,
            imeAction = ImeAction.Done, onImeAction = submit, focusRequester = password,
        )
        TextLink("Lupa kata sandi?", onForgotPassword, Modifier.align(Alignment.End))
        NusakaButton("Masuk", onClick = submit, loading = s.loading)
        SwitchLink("Belum punya akun? ", "Daftar", onGoRegister)
    }
}
