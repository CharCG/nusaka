package com.nusaka.app.ui.feature.auth

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import com.nusaka.app.domain.AuthField
import com.nusaka.app.domain.model.PasswordResetChallenge
import com.nusaka.app.ui.common.GaruRelaxed
import com.nusaka.app.ui.common.NusakaButton
import com.nusaka.app.ui.common.NusakaIcons
import com.nusaka.app.ui.common.NusakaTextField
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaType as T

@Composable
fun ForgotPasswordScreen(
    onBack: () -> Unit,
    onSent: (email: String, challenge: PasswordResetChallenge) -> Unit,
    vm: ForgotPasswordViewModel = hiltViewModel(),
) {
    val s = vm.state
    val email = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    FocusFirstError(s.errors.attempt, (s.errors[AuthField.EMAIL] != null) to email)
    val submit = { focus.clearFocus(); vm.submit(onSent) }

    AuthHeroScaffold(
        title = "Lupa kata sandi",
        greeting = "Tenang, kita atur ulang bareng!",
        onBack = onBack,
        mascot = { GaruRelaxed(it) },
    ) {
        Text("Masukkan email akunmu. Kami kirim kode OTP 6 digit untuk membuat kata sandi baru.", style = T.Body, color = C.TextSecondary)
        FormErrorBanner(s.errors.form)
        NusakaTextField(
            "Email", s.email, vm::onEmail, placeholder = "Masukkan email", error = s.errors[AuthField.EMAIL],
            leadingIcon = NusakaIcons.Mail, keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Send, onImeAction = submit,
            focusRequester = email, onFocusLost = vm::blurEmail,
        )
        NusakaButton("Kirim kode", onClick = submit, loading = s.loading)
    }
}
