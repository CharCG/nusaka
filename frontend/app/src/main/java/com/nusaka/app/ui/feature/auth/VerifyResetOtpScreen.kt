package com.nusaka.app.ui.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nusaka.app.domain.AuthRules
import com.nusaka.app.ui.common.GaruWithLetter
import com.nusaka.app.ui.common.NusakaButton
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaDimens as D
import com.nusaka.app.ui.theme.NusakaType as T

@Composable
fun VerifyResetOtpScreen(
    onBack: () -> Unit,
    onVerified: (resetToken: String) -> Unit,
    onBackToLogin: () -> Unit,
    vm: VerifyResetOtpViewModel = hiltViewModel(),
) {
    val s = vm.state
    val focus = LocalFocusManager.current
    val submit = { focus.clearFocus(); vm.verify(onVerified) }

    AuthHeroScaffold(
        title = "Masukkan kode OTP",
        greeting = "Cek kotak masukmu, ya! Garu sudah kirim kode 6 digit ke sana.",
        onBack = onBack,
        mascot = { GaruWithLetter(it) },
        mascotSize = MascotWithPropSize,
    ) {
        Text(
            "Kalau ${vm.email} terdaftar, kode OTP 6 digit sudah dikirim ke sana. " +
                "Kode berlaku ${vm.expiresInMinutes} menit. Cek juga folder spam, ya.",
            style = T.Body,
            color = C.TextSecondary,
        )
        FormErrorBanner(s.formError)
        OtpCodeField(
            value = s.otp,
            hasError = s.otpError != null,
            enabled = !s.verifying,
            onValueChange = vm::onOtpChange,
            onDone = submit,
        )
        s.otpError?.let {
            Text(
                it,
                style = T.Label,
                color = C.DangerText,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        NusakaButton("Verifikasi kode", onClick = submit, loading = s.verifying)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (vm.secondsLeft > 0) {
                Text(
                    "Kirim ulang dalam %d:%02d".format(vm.secondsLeft / 60, vm.secondsLeft % 60),
                    style = T.Label,
                    color = C.TextSecondary,
                    modifier = Modifier.clip(CircleShape).background(C.Subtle).padding(horizontal = 14.dp, vertical = 10.dp),
                )
            } else {
                TextLink(if (s.resending) "Mengirim…" else "Kirim ulang kode", onClick = vm::resend)
            }
        }
        s.status?.let {
            Text(
                it,
                style = T.Label,
                color = C.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        SwitchLink("Sudah ingat kata sandimu? ", "Kembali ke Masuk", onBackToLogin)
    }
}

@Composable
private fun OtpCodeField(
    value: String,
    hasError: Boolean,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    val requester = remember { FocusRequester() }
    val interaction = remember { MutableInteractionSource() }
    Column(Modifier.fillMaxWidth()) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = TextStyle.Default,
            cursorBrush = SolidColor(C.Primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(requester)
                .clickable(interactionSource = interaction, indication = null, enabled = enabled) { requester.requestFocus() }
                .semantics { contentDescription = "Kode OTP 6 digit" },
            decorationBox = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    repeat(AuthRules.OTP_LENGTH) { index ->
                        val char = value.getOrNull(index)?.toString().orEmpty()
                        val isActive = index == value.length.coerceAtMost(AuthRules.OTP_LENGTH - 1) && enabled
                        val borderColor = when {
                            hasError -> C.Danger
                            isActive || char.isNotEmpty() -> C.Primary
                            else -> C.Border
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(D.RadiusMd))
                                .background(C.Surface)
                                .border(2.dp, borderColor, RoundedCornerShape(D.RadiusMd)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = char,
                                style = T.H3,
                                color = C.TextPrimary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            },
        )
    }
}
