package com.nusaka.app.feature.auth

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nusaka.app.core.ui.common.GaruAction
import com.nusaka.app.core.ui.common.GaruAnimated
import com.nusaka.app.core.ui.common.GaruReading
import com.nusaka.app.core.ui.common.GaruWithFlag
import com.nusaka.app.core.ui.common.NusakaButton
import com.nusaka.app.core.ui.common.NusakaIcons
import com.nusaka.app.core.ui.common.NusakaTextField

@Composable
fun ResetPasswordScreen(onDone: () -> Unit, onRequestNewCode: () -> Unit, vm: ResetPasswordViewModel = hiltViewModel()) {
    val s = vm.state
    when (s.step) {
        ResetStep.Done -> ResultLayout(
            title = "Kata sandi sudah diganti!",
            body = "Masuk dengan kata sandi barumu dan lanjut belajar bareng Garu.",
            primary = "Masuk sekarang" to onDone,
        ) { GaruWithFlag(Modifier.size(200.dp)) }

        ResetStep.TokenExpired -> ResultLayout(
            title = "Sesi atur ulang kedaluwarsa",
            body = "Sesi atur ulang kata sandi sudah kedaluwarsa atau sudah dipakai. Minta kode OTP baru, ya.",
            primary = "Minta kode baru" to onRequestNewCode,
            secondary = "Kembali ke Masuk" to onDone,
        ) { GaruAnimated(Modifier.size(160.dp), playOnStart = GaruAction.Sad, tapAction = GaruAction.Sad) }

        ResetStep.Form -> {
            val password = remember { FocusRequester() }
            val confirm = remember { FocusRequester() }
            val focus = LocalFocusManager.current
            FocusFirstError(s.attempt, (s.passwordError != null) to password, (s.confirmError != null) to confirm)
            val submit = { focus.clearFocus(); vm.submit() }
            AuthHeroScaffold(
                title = "Kata sandi baru",
                greeting = "Buat kata sandi barumu, ya!",
                onBack = onDone,
                mascot = { GaruReading(it) },
            ) {
                FormErrorBanner(s.formError)
                NusakaTextField(
                    "Kata sandi baru", s.password, vm::onPassword, placeholder = "Minimal 8 karakter", error = s.passwordError,
                    leadingIcon = NusakaIcons.Lock, isPassword = true,
                    imeAction = ImeAction.Next, onImeAction = { confirm.requestFocus() },
                    focusRequester = password, onFocusLost = vm::blurPassword,
                )
                NusakaTextField(
                    "Ulangi kata sandi", s.confirm, vm::onConfirm, placeholder = "Ketik sekali lagi", error = s.confirmError,
                    leadingIcon = NusakaIcons.Lock, isPassword = true,
                    imeAction = ImeAction.Done, onImeAction = submit, focusRequester = confirm,
                )
                NusakaButton("Simpan kata sandi", onClick = submit, loading = s.loading)
            }
        }
    }
}
