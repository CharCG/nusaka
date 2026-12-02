package com.nusaka.app.ui.feature.auth

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nusaka.app.ui.common.GaruWithLetter
import com.nusaka.app.ui.common.NusakaButton
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaType as T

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
