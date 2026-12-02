package com.nusaka.app.ui.feature.profile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nusaka.app.BuildConfig
import com.nusaka.app.domain.model.DailyGoal
import com.nusaka.app.domain.model.LearningPreferences
import com.nusaka.app.ui.common.*
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaDimens as D
import com.nusaka.app.ui.theme.NusakaType as T
import kotlinx.coroutines.delay

private enum class Sheet { Profile, Password, Language, Goal, Time, Help, Terms, Logout }

@Composable
fun SettingsScreen(onBack: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    var pendingTime by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val context = LocalContext.current
    val user = vm.user

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val t = pendingTime
        pendingTime = null
        if (t != null) vm.setReminder(granted, t.first, t.second) else vm.setReminder(granted)
    }
    val turnReminderOn: (Int?, Int?) -> Unit = { hour, minute ->
        val needsAsk = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsAsk) {
            pendingTime = if (hour != null && minute != null) hour to minute else null
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vm.setReminder(true, hour, minute)
        }
    }

    LaunchedEffect(vm.notice) { if (vm.notice != null) { delay(2200); vm.notice = null } }

    Box(Modifier.fillMaxSize().background(C.Subtle)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            TopBar("Pengaturan", onBack, Modifier.padding(start = 8.dp, top = 8.dp))
            if (user == null && vm.loadError != null) {
                ErrorBox(vm.loadError!!, onRetry = { vm.load() })
                return@Column
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(start = D.ScreenMargin, end = D.ScreenMargin, bottom = 24.dp).navigationBarsPadding(),
            ) {
                Group("Akun") {
                    NavRow("Profil & nama", user?.displayName) { if (user != null) { vm.clearProfileErrors(); sheet = Sheet.Profile } }
                    Divider()
                    InfoRow("Email", user?.email)
                    Divider()
                    NavRow("Kata sandi", "Ubah lewat email") { if (user != null) { vm.clearProfileErrors(); sheet = Sheet.Password } }
                }
                Group("Belajar") {
                    NavRow("Bahasa", LanguageNames.short(prefs.languageCode ?: LearningPreferences.DEFAULT_LANGUAGE)) { sheet = Sheet.Language }
                    Divider()
                    NavRow("Target harian", prefs.dailyGoal?.let { "${it.minutes} mnt" } ?: "Belum dipilih") { sheet = Sheet.Goal }
                }
                Group("Notifikasi") {
                    SwitchRow("Pengingat harian", null, prefs.reminderEnabled) { on ->
                        if (on) turnReminderOn(null, null) else vm.setReminder(false)
                    }
                    Divider()
                    NavRow("Jam pengingat", "%02d.%02d".format(prefs.reminderHour, prefs.reminderMinute)) { sheet = Sheet.Time }
                }
                Group("Lainnya") {
                    NavRow("Bantuan & masukan", null) { sheet = Sheet.Help }
                    Divider()
                    NavRow("Syarat & Kebijakan Privasi", null) { sheet = Sheet.Terms }
                }
                Spacer(Modifier.height(20.dp))
                NusakaButton("Keluar", onClick = { sheet = Sheet.Logout }, style = ButtonStyle.Ghost)
                Spacer(Modifier.height(8.dp))
                Text("Nusaka versi ${BuildConfig.VERSION_NAME}", style = T.Caption, color = C.TextSecondary,
                    modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }

        vm.notice?.let {
            Text(
                it, style = T.Label, color = C.OnColor,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp)
                    .clip(CircleShape).background(C.TextPrimary).padding(horizontal = 16.dp, vertical = 10.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }

    when (sheet) {
        Sheet.Profile -> user?.let { ProfileDialog(it.nickname.orEmpty(), it.username, vm) { sheet = null } }
        Sheet.Password -> PasswordDialog(vm, user?.email.orEmpty()) { sheet = null }
        Sheet.Language -> ChoiceDialog(
            title = "Bahasa yang dipelajari",
            options = vm.languages.map { it.code to LanguageNames.full(it.code, it.name) },
            selected = prefs.languageCode ?: LearningPreferences.DEFAULT_LANGUAGE,
            onPick = { vm.setLanguage(it); sheet = null }, onDismiss = { sheet = null },
            empty = "Daftar bahasa belum bisa dimuat. Cek internetmu lalu coba lagi.",
        )
        Sheet.Goal -> ChoiceDialog(
            title = "Target harian",
            options = DailyGoal.entries.map { it.name to "${it.title} (${it.minutes} menit)" },
            selected = prefs.dailyGoal?.name,
            onPick = { name -> vm.setGoal(DailyGoal.valueOf(name)); sheet = null }, onDismiss = { sheet = null },
        )
        Sheet.Time -> TimeDialog(prefs.reminderHour, prefs.reminderMinute, onPick = { h, m ->
            sheet = null
            if (prefs.reminderEnabled) vm.setReminder(true, h, m) else turnReminderOn(h, m)
        }, onDismiss = { sheet = null })
        Sheet.Help -> NusakaDialog(
            title = "Segera hadir", icon = NusakaIcons.Mail,
            message = "Halaman bantuan dan formulir masukan sedang disiapkan. Sementara itu, ceritakan masukanmu ke tim Nusaka, ya!",
            confirmText = "Oke", onConfirm = { sheet = null }, onDismiss = { sheet = null },
        )
        Sheet.Terms -> NusakaDialog(
            title = "Segera hadir", icon = NusakaIcons.Book,
            message = "Syarat & Ketentuan dan Kebijakan Privasi Nusaka sedang disiapkan.",
            confirmText = "Oke", onConfirm = { sheet = null }, onDismiss = { sheet = null },
        )
        Sheet.Logout -> NusakaDialog(
            title = "Keluar dari Nusaka?",
            message = "Progresmu tersimpan di akunmu. Masuk lagi kapan saja untuk melanjutkan.",
            confirmText = "Keluar", confirmStyle = ButtonStyle.Danger, onConfirm = { sheet = null; vm.logout() },
            dismissText = "Batal", onDismiss = { sheet = null },
        )
        null -> Unit
    }
}

@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Spacer(Modifier.height(16.dp))
    Text(title.uppercase(), style = T.CaptionBold, color = C.TextSecondary,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp).semantics { heading() })
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(D.RadiusLg)).background(C.Surface)
            .border(2.dp, C.Border, RoundedCornerShape(D.RadiusLg)),
        content = content,
    )
}

@Composable
private fun Divider() = Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(1.dp).background(C.Border))

@Composable
private fun NavRow(label: String, value: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onClick).padding(
            horizontal = 16.dp,
            vertical = 12.dp,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = T.Body, modifier = Modifier.weight(1f))
        value?.let {
            Spacer(Modifier.width(12.dp))
            Text(it, style = T.Label, color = C.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 170.dp))
        }
        Spacer(Modifier.width(6.dp))
        NIcon(NusakaIcons.ChevronRight, size = 16.dp, tint = C.TextSecondary)
    }
}

@Composable
private fun InfoRow(label: String, value: String?) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).semantics(mergeDescendants = true) {}.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = T.Body)
        Spacer(Modifier.width(12.dp))
        Text(value.orEmpty(), style = T.Label, color = C.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f), textAlign = TextAlign.End)
    }
}

@Composable
private fun SwitchRow(label: String, hint: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = T.Body)
            hint?.let { Text(it, style = T.Caption, color = C.TextSecondary) }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked, onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = C.SuccessStrong, checkedThumbColor = C.OnColor,
                uncheckedTrackColor = C.Border, uncheckedThumbColor = C.OnColor, uncheckedBorderColor = C.Border,
            ),
        )
    }
}

@Composable
private fun ProfileDialog(nickname: String, username: String, vm: SettingsViewModel, onClose: () -> Unit) {
    var nick by remember { mutableStateOf(nickname) }
    var name by remember { mutableStateOf(username) }
    NusakaDialog(
        title = "Profil & nama",
        confirmText = if (vm.saving) "Menyimpan…" else "Simpan",
        onConfirm = { if (!vm.saving) vm.saveProfile(nick, name, onClose) },
        dismissText = "Batal", onDismiss = onClose,
    ) {
        NusakaTextField("Nama panggilan", nick, { nick = it }, placeholder = "Budi", error = vm.nicknameError,
            helper = "Tampil di profil dan papan peringkat", imeAction = ImeAction.Next, capitalization = KeyboardCapitalization.Words)
        Spacer(Modifier.height(12.dp))
        NusakaTextField("Nama pengguna", name, { name = it.lowercase() }, placeholder = "budi_jawa", error = vm.usernameError,
            helper = "3–30 karakter: huruf, angka, atau _", imeAction = ImeAction.Done,
            onImeAction = { vm.saveProfile(nick, name, onClose) })
        vm.formError?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, style = T.Label, color = C.DangerText, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
}

@Composable
private fun PasswordDialog(vm: SettingsViewModel, email: String, onClose: () -> Unit) {
    val sent = vm.linkSentTo
    if (sent != null) {
        NusakaDialog(
            title = "Cek emailmu", icon = NusakaIcons.Mail,
            message = "Tautan untuk membuat kata sandi baru sudah dikirim ke $sent. Tautannya berlaku sebentar, jadi segera dibuka ya.",
            confirmText = "Oke", onConfirm = { vm.linkSentTo = null; onClose() }, onDismiss = { vm.linkSentTo = null; onClose() },
        )
    } else {
        NusakaDialog(
            title = "Ubah kata sandi", icon = NusakaIcons.Mail,
            message = "Garu akan mengirim tautan ke $email. Buka tautannya untuk membuat kata sandi baru.",
            confirmText = if (vm.sendingLink) "Mengirim…" else "Kirim tautan",
            onConfirm = { if (!vm.sendingLink) vm.sendPasswordLink() },
            dismissText = "Batal", onDismiss = onClose,
        ) {
            vm.formError?.let {
                Text(
                    it,
                    style = T.Label,
                    color = C.DangerText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

@Composable
private fun ChoiceDialog(
    title: String,
    options: List<Pair<String, String>>,
    selected: String?,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
    empty: String? = null,
) {
    NusakaDialog(title = title, confirmText = "Tutup", onConfirm = onDismiss, onDismiss = onDismiss) {
        if (options.isEmpty() && empty != null) Text(empty, style = T.Body, color = C.TextSecondary)
        options.forEach { (key, label) ->
            val isSelected = key == selected
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(D.RadiusMd))
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onPick(key) })
                    .background(if (isSelected) C.PrimarySoft else C.Surface)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, style = if (isSelected) T.BodyBold else T.Body, modifier = Modifier.weight(1f))
                if (isSelected) NIcon(NusakaIcons.Check, size = 20.dp, tint = C.SecondaryText)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(hour: Int, minute: Int, onPick: (Int, Int) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = true)
    NusakaDialog(
        title = "Jam pengingat",
        confirmText = "Simpan", onConfirm = { onPick(state.hour, state.minute) },
        dismissText = "Batal", onDismiss = onDismiss,
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TimePicker(
                state = state,
                colors = TimePickerDefaults.colors(
                    clockDialColor = C.Subtle, selectorColor = C.Primary,
                    timeSelectorSelectedContainerColor = C.PrimarySoft, timeSelectorSelectedContentColor = C.TextPrimary,
                    timeSelectorUnselectedContainerColor = C.Subtle,
                ),
            )
        }
    }
}
