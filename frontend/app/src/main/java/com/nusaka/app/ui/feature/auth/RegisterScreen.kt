package com.nusaka.app.ui.feature.auth

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nusaka.app.domain.AuthField
import com.nusaka.app.ui.common.GaruWithFlag
import com.nusaka.app.ui.common.NusakaButton
import com.nusaka.app.ui.common.NusakaIcons
import com.nusaka.app.ui.common.NusakaTextField
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaType as T

@Composable
fun RegisterScreen(
    onRegistered: () -> Unit,
    onGoLogin: () -> Unit,
    onBack: (() -> Unit)? = null,
    vm: RegisterViewModel = hiltViewModel(),
) {
    val s = vm.state
    val username = remember { FocusRequester() }
    val email = remember { FocusRequester() }
    val password = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    FocusFirstError(
        s.errors.attempt,
        (s.errors[AuthField.USERNAME] != null) to username,
        (s.errors[AuthField.EMAIL] != null) to email,
        (s.errors[AuthField.PASSWORD] != null) to password,
    )
    val submit = { focus.clearFocus(); vm.submit(onRegistered) }

    AuthHeroScaffold(
        title = "Daftar akun",
        greeting = "Ayo kenalan! Buat akun supaya progres dan permatamu tersimpan aman.",
        onBack = onBack,
        mascot = { GaruWithFlag(it) },
        mascotSize = MascotWithPropSize,
    ) {
        FormErrorBanner(s.errors.form)
        NusakaTextField(
            "Nama pengguna", s.username, vm::onUsername, placeholder = "Masukkan nama pengguna", error = s.errors[AuthField.USERNAME],
            helper = "3–30 karakter: huruf, angka, atau _", leadingIcon = NusakaIcons.User, keyboardType = KeyboardType.Ascii,
            imeAction = ImeAction.Next, onImeAction = { email.requestFocus() },
            focusRequester = username, onFocusLost = vm::blurUsername,
        )
        NusakaTextField(
            "Email", s.email, vm::onEmail, placeholder = "Masukkan email", error = s.errors[AuthField.EMAIL],
            leadingIcon = NusakaIcons.Mail, keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next, onImeAction = { password.requestFocus() },
            focusRequester = email, onFocusLost = vm::blurEmail,
        )
        NusakaTextField(
            "Kata sandi", s.password, vm::onPassword, placeholder = "Buat kata sandi", error = s.errors[AuthField.PASSWORD],
            helper = "Minimal 8 karakter", leadingIcon = NusakaIcons.Lock, isPassword = true,
            imeAction = ImeAction.Done, onImeAction = submit,
            focusRequester = password, onFocusLost = vm::blurPassword,
        )
        Spacer(Modifier.height(4.dp))
        NusakaButton("Daftar", onClick = submit, loading = s.loading)
        Text(
            "Dengan mendaftar, kamu setuju dengan Syarat & Ketentuan dan Kebijakan Privasi Nusaka.",
            style = T.Caption, color = C.TextSecondary, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        SwitchLink("Sudah punya akun? ", "Masuk", onGoLogin)
    }
}
