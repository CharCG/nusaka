package com.nusaka.app.ui.feature.auth

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nusaka.app.R
import com.nusaka.app.domain.AuthField
import com.nusaka.app.ui.common.ButtonStyle
import com.nusaka.app.ui.common.GaruAction
import com.nusaka.app.ui.common.GaruAnimated
import com.nusaka.app.ui.common.GaruReading
import com.nusaka.app.ui.common.GaruRelaxed
import com.nusaka.app.ui.common.GaruWithFlag
import com.nusaka.app.ui.common.GaruWithLetter
import com.nusaka.app.ui.common.NIcon
import com.nusaka.app.ui.common.NusakaButton
import com.nusaka.app.ui.common.NusakaDialog
import com.nusaka.app.ui.common.NusakaIconButton
import com.nusaka.app.ui.common.NusakaIcons
import com.nusaka.app.ui.common.NusakaTextField
import com.nusaka.app.ui.common.SpeechBubble
import com.nusaka.app.ui.common.TopBar
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaDimens as D
import com.nusaka.app.ui.theme.NusakaType as T

private val MascotSize = 112.dp
private val MascotWithPropSize = 136.dp

@Composable
private fun AuthHeroScaffold(
    title: String,
    greeting: String,
    onBack: (() -> Unit)?,
    mascot: @Composable (Modifier) -> Unit,
    mascotSize: Dp = MascotSize,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize().background(C.Page)) {
        val panelMin = (maxHeight - 200.dp).coerceAtLeast(0.dp)
        Column(Modifier.fillMaxSize().imePadding().verticalScroll(scroll)) {
            Box(Modifier.fillMaxWidth()) {
                Image(
                    painterResource(R.drawable.auth_hero_bg), contentDescription = null,
                    contentScale = ContentScale.Crop, alignment = Alignment.BottomCenter,
                    modifier = Modifier.matchParentSize(),
                )
                Column(Modifier.fillMaxWidth().statusBarsPadding().padding(bottom = D.RadiusXl + 8.dp)) {
                    Box(Modifier.padding(start = 8.dp, top = 8.dp).size(48.dp)) {
                        if (onBack != null) {
                            Box(Modifier.align(Alignment.Center).size(40.dp).clip(CircleShape).background(C.Surface.copy(alpha = 0.85f)))
                            NusakaIconButton(NusakaIcons.Back, "Kembali", onBack, tint = C.TextPrimary)
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = D.ScreenMargin),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        mascot(Modifier.size(mascotSize))
                        Spacer(Modifier.width(8.dp))
                        SpeechBubble(greeting, Modifier.weight(1f))
                    }
                }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .offset(y = -D.RadiusXl)
                    .heightIn(min = panelMin)
                    .clip(RoundedCornerShape(topStart = D.RadiusXl, topEnd = D.RadiusXl))
                    .background(C.Page)
                    .navigationBarsPadding()
                    .padding(start = D.ScreenMargin, end = D.ScreenMargin, top = D.SectionGap, bottom = D.SectionGap),
                verticalArrangement = Arrangement.spacedBy(D.ControlGap),
            ) {
                Text(title, style = T.H2, modifier = Modifier.semantics { heading() })
                content()
            }
        }
        val fadeDistance = with(density) { 48.dp.toPx() }
        Box(
            Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars)
                .graphicsLayer { alpha = (scroll.value / fadeDistance).coerceIn(0f, 1f) }
                .background(C.PrimarySoft),
        )
    }
}

@Composable
private fun AuthScaffold(
    onBack: (() -> Unit)?,
    bottom: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().background(C.Page).statusBarsPadding().navigationBarsPadding()) {
        TopBar("", onBack, Modifier.padding(start = 8.dp, end = D.ScreenMargin, top = 8.dp))
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = D.ScreenMargin),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
        Column(
            Modifier.fillMaxWidth().padding(start = D.ScreenMargin, end = D.ScreenMargin, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = bottom,
        )
    }
}

@Composable
private fun FormErrorBanner(message: String?) {
    if (message == null) return
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(D.RadiusMd)).background(C.DangerSoft).padding(12.dp)
            .semantics { liveRegion = LiveRegionMode.Assertive },
    ) { Text(message, style = T.Label, color = C.DangerText) }
}

@Composable
private fun TextLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(D.RadiusMd))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = T.Label, color = C.SecondaryText) }
}

@Composable
private fun SwitchLink(prefix: String, action: String, onClick: () -> Unit) {
    Text(
        buildAnnotatedString {
            append(prefix)
            withStyle(SpanStyle(color = C.SecondaryText)) { append(action) }
        },
        style = T.Label, color = C.TextSecondary, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(D.RadiusMd))
            .clickable(role = Role.Button, onClick = onClick).padding(vertical = 14.dp),
    )
}

@Composable
private fun OrDivider() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(2.dp).background(C.Border))
        Text("atau", style = T.Label, color = C.TextSecondary, modifier = Modifier.padding(horizontal = 16.dp))
        Box(Modifier.weight(1f).height(2.dp).background(C.Border))
    }
}

@Composable
private fun GoogleButton(text: String, onClick: () -> Unit) {
    NusakaButton(text, onClick = onClick, style = ButtonStyle.Outline, leading = { NIcon(NusakaIcons.Google, size = 22.dp) })
}

@Composable
private fun TermsText(onOpen: (String) -> Unit) {
    val link = TextLinkStyles(SpanStyle(color = C.SecondaryText, fontWeight = FontWeight.Bold))
    Text(
        buildAnnotatedString {
            append("Dengan mendaftar, kamu setuju dengan ")
            withLink(LinkAnnotation.Clickable("terms", link) { onOpen("Syarat & Ketentuan") }) { append("Syarat & Ketentuan") }
            append(" dan ")
            withLink(LinkAnnotation.Clickable("privacy", link) { onOpen("Kebijakan Privasi") }) { append("Kebijakan Privasi") }
            append(" Nusaka.")
        },
        style = T.Caption, color = C.TextSecondary, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ComingSoonDialog(what: String?, onDismiss: () -> Unit) {
    if (what == null) return
    NusakaDialog(
        title = "Segera hadir",
        message = "$what sedang kami siapkan. Untuk sekarang, pakai email dulu, ya!",
        icon = NusakaIcons.Celebrate,
        confirmText = "Oke",
        onConfirm = onDismiss,
        onDismiss = onDismiss,
    )
}

@Composable
private fun FocusFirstError(attempt: Int, vararg fields: Pair<Boolean, FocusRequester>) {
    LaunchedEffect(attempt) {
        if (attempt > 0) fields.firstOrNull { it.first }?.second?.requestFocus()
    }
}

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
    var comingSoon by remember { mutableStateOf<String?>(null) }
    ComingSoonDialog(comingSoon) { comingSoon = null }
    FocusFirstError(s.errors.attempt, (s.errors[AuthField.EMAIL] != null) to email, (s.errors[AuthField.PASSWORD] != null) to password)
    val submit = { focus.clearFocus(); vm.submit(onLoggedIn) }

    AuthHeroScaffold(
        title = "Masuk",
        greeting = "Halo lagi! Senang ketemu kamu. Yuk lanjut belajar!",
        onBack = onBack,
        mascot = { GaruAnimated(it, playOnStart = GaruAction.Wave, tapAction = GaruAction.Wave) },
    ) {
        FormErrorBanner(s.errors.form)
        NusakaTextField(
            "Email", s.email, vm::onEmail, placeholder = "nama@email.com", error = s.errors[AuthField.EMAIL],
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
        OrDivider()
        GoogleButton("Masuk dengan Google") { comingSoon = "Masuk dengan Google" }
        SwitchLink("Belum punya akun? ", "Daftar", onGoRegister)
    }
}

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
    var comingSoon by remember { mutableStateOf<String?>(null) }
    ComingSoonDialog(comingSoon) { comingSoon = null }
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
            "Nama pengguna", s.username, vm::onUsername, placeholder = "budi_jawa", error = s.errors[AuthField.USERNAME],
            helper = "3–30 karakter: huruf, angka, atau _", leadingIcon = NusakaIcons.User, keyboardType = KeyboardType.Ascii,
            imeAction = ImeAction.Next, onImeAction = { email.requestFocus() },
            focusRequester = username, onFocusLost = vm::blurUsername,
        )
        NusakaTextField(
            "Email", s.email, vm::onEmail, placeholder = "nama@email.com", error = s.errors[AuthField.EMAIL],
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
        OrDivider()
        GoogleButton("Daftar dengan Google") { comingSoon = "Daftar dengan Google" }
        TermsText { comingSoon = it }
        SwitchLink("Sudah punya akun? ", "Masuk", onGoLogin)
    }
}

@Composable
fun ForgotPasswordScreen(onBack: () -> Unit, onSent: (email: String) -> Unit, vm: ForgotPasswordViewModel = hiltViewModel()) {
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
        Text("Masukkan email akunmu. Kami kirim tautan untuk membuat kata sandi baru.", style = T.Body, color = C.TextSecondary)
        FormErrorBanner(s.errors.form)
        NusakaTextField(
            "Email", s.email, vm::onEmail, placeholder = "nama@email.com", error = s.errors[AuthField.EMAIL],
            leadingIcon = NusakaIcons.Mail, keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Send, onImeAction = submit,
            focusRequester = email, onFocusLost = vm::blurEmail,
        )
        NusakaButton("Kirim tautan", onClick = submit, loading = s.loading)
    }
}

@Composable
fun CheckEmailScreen(onBack: () -> Unit, onBackToLogin: () -> Unit, vm: CheckEmailViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val openEmailApp = {
        val intent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_EMAIL)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { context.startActivity(intent) } catch (e: ActivityNotFoundException) { vm.noEmailApp() }
    }

    AuthHeroScaffold(
        title = "Cek emailmu",
        greeting = "Cek kotak masukmu, ya! Tautannya Garu titipkan di sana.",
        onBack = onBack,
        mascot = { GaruWithLetter(it) },
        mascotSize = MascotWithPropSize,
    ) {
        Text(
            "Kalau ${vm.email} terdaftar, tautan untuk membuat kata sandi baru sudah dikirim ke sana. " +
                "Tautannya berlaku 30 menit. Cek juga folder spam, ya.",
            style = T.Body, color = C.TextSecondary,
        )
        NusakaButton("Buka aplikasi email", onClick = openEmailApp)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (vm.secondsLeft > 0) {
                Text(
                    "Kirim ulang dalam %d:%02d".format(vm.secondsLeft / 60, vm.secondsLeft % 60),
                    style = T.Label, color = C.TextSecondary,
                    modifier = Modifier.clip(CircleShape).background(C.Subtle).padding(horizontal = 14.dp, vertical = 10.dp),
                )
            } else {
                TextLink(if (vm.sending) "Mengirim…" else "Kirim ulang tautan", onClick = vm::resend)
            }
        }
        vm.status?.let {
            Text(
                it, style = T.Label, color = C.TextSecondary, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        SwitchLink("Sudah ingat kata sandimu? ", "Kembali ke Masuk", onBackToLogin)
    }
}

@Composable
fun ResetPasswordScreen(onDone: () -> Unit, onRequestNewLink: () -> Unit, vm: ResetPasswordViewModel = hiltViewModel()) {
    val s = vm.state
    when (s.step) {
        ResetStep.Done -> ResultLayout(
            title = "Kata sandi sudah diganti!",
            body = "Sekarang masuk dengan kata sandi barumu, lalu lanjut belajar bersama Garu.",
            primary = "Masuk sekarang" to onDone,
        ) { GaruWithFlag(Modifier.size(200.dp)) }

        ResetStep.LinkExpired -> ResultLayout(
            title = "Tautannya sudah kedaluwarsa",
            body = "Tautan atur ulang hanya berlaku 30 menit dan sekali pakai. Minta tautan baru, ya.",
            primary = "Minta tautan baru" to onRequestNewLink,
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
                greeting = "Yuk, buat kata sandi baru yang gampang kamu ingat!",
                onBack = onDone,
                mascot = { GaruReading(it) },
            ) {
                Text("Minimal 8 karakter. Setelah ini, masuk dengan kata sandi barumu.", style = T.Body, color = C.TextSecondary)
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

@Composable
private fun ResultLayout(
    title: String,
    body: String,
    primary: Pair<String, () -> Unit>,
    secondary: Pair<String, () -> Unit>? = null,
    mascot: @Composable () -> Unit,
) {
    AuthScaffold(
        onBack = null,
        bottom = {
            NusakaButton(primary.first, onClick = primary.second)
            if (secondary != null) NusakaButton(secondary.first, onClick = secondary.second, style = ButtonStyle.Ghost)
        },
    ) {
        Spacer(Modifier.height(32.dp))
        mascot()
        Spacer(Modifier.height(16.dp))
        Text(title, style = T.H2, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(8.dp))
        Text(body, style = T.Body, color = C.TextSecondary, textAlign = TextAlign.Center)
    }
}
