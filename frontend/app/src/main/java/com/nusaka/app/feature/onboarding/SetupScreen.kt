package com.nusaka.app.feature.onboarding

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.nusaka.app.R
import com.nusaka.app.core.storage.DailyGoal
import com.nusaka.app.core.storage.LearningPreferences
import com.nusaka.app.core.ui.common.ButtonStyle
import com.nusaka.app.core.ui.common.DepthSurface
import com.nusaka.app.core.ui.common.ErrorBox
import com.nusaka.app.core.ui.common.GaruReading
import com.nusaka.app.core.ui.common.GaruWithBell
import com.nusaka.app.core.ui.common.LoadingBox
import com.nusaka.app.core.ui.common.NIcon
import com.nusaka.app.core.ui.common.NusakaButton
import com.nusaka.app.core.ui.common.NusakaIconButton
import com.nusaka.app.core.ui.common.NusakaIcons
import com.nusaka.app.core.ui.common.NusakaProgressBar
import com.nusaka.app.core.ui.common.SpeechBubble
import com.nusaka.app.core.ui.common.UiState
import com.nusaka.app.core.ui.common.languageLabel
import com.nusaka.app.core.ui.theme.NusakaColors as C
import com.nusaka.app.core.ui.theme.NusakaDimens as D
import com.nusaka.app.core.ui.theme.NusakaType as T
import kotlinx.coroutines.launch

internal const val STEPS = 3

@Composable
fun SetupScreen(onExit: () -> Unit, onFinished: () -> Unit, vm: SetupViewModel = hiltViewModel()) {
    BackHandler { if (!vm.back()) onExit() }
    val back = { if (!vm.back()) onExit() }
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.finish(reminderOn = granted, onDone = onFinished)
    }
    val enableReminder = {
        val needsAsk = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsAsk) permission.launch(Manifest.permission.POST_NOTIFICATIONS) else vm.finish(true, onFinished)
    }

    AnimatedContent(
        targetState = vm.step,
        transitionSpec = {
            val dir = if (targetState > initialState) 1 else -1
            (slideInHorizontally(tween(220)) { w -> dir * w / 8 } + fadeIn(tween(220))) togetherWith fadeOut(tween(120))
        },
        label = "setup-step",
    ) { step ->
        when (step) {
            0 -> QuestionStep(step, "Mau belajar bahasa apa?", back, vm.canContinue, vm::next) {
                LanguageOptions(vm)
            }
            1 -> QuestionStep(step, "Target belajar harian?", back, vm.canContinue, vm::next) {
                DailyGoal.entries.forEach { g -> OptionCard(g.title, "${g.minutes} menit / hari", vm.goal == g) { vm.pickGoal(g) } }
            }
            else -> ReminderStep(vm.goal, vm.saving, back, onEnable = enableReminder, onSkip = { vm.finish(false, onFinished) })
        }
    }
}

@Composable
private fun SetupHeader(step: Int, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp, end = D.ScreenMargin, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NusakaIconButton(NusakaIcons.Back, "Kembali", onBack, tint = C.TextPrimary)
        Spacer(Modifier.width(4.dp))
        NusakaProgressBar((step + 1) / STEPS.toFloat(), Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text("${step + 1}/$STEPS", style = T.Label, color = C.TextSecondary)
    }
}

@Composable
private fun QuestionStep(
    step: Int,
    question: String,
    onBack: () -> Unit,
    canContinue: Boolean,
    onNext: () -> Unit,
    options: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().background(C.Page).statusBarsPadding().navigationBarsPadding()) {
        SetupHeader(step, onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = D.ScreenMargin, end = D.ScreenMargin, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GaruReading(Modifier.size(88.dp))
                Spacer(Modifier.width(12.dp))
                SpeechBubble(question, Modifier.weight(1f))
            }
            Spacer(Modifier.height(4.dp))
            options()
        }
        NusakaButton("Lanjut", onClick = onNext, enabled = canContinue, modifier = Modifier.padding(D.ScreenMargin))
    }
}

@Composable
private fun OptionCard(title: String, subtitle: String?, selected: Boolean, onClick: () -> Unit) {
    DepthSurface(
        modifier = Modifier.fillMaxWidth().semantics { this.selected = selected },
        color = if (selected) C.PrimarySoft else C.Surface,
        depthColor = if (selected) C.PrimaryDepth else C.DepthNeutral,
        shape = RoundedCornerShape(D.RadiusMd),
        border = BorderStroke(2.dp, if (selected) C.PrimaryDepth else C.DepthNeutral),
        onClick = onClick,
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = T.BodyBold)
                if (subtitle != null) Text(subtitle, style = T.Caption, color = C.TextSecondary)
            }
            if (selected) NIcon(NusakaIcons.Check, size = 20.dp, tint = C.SecondaryText, contentDescription = "Dipilih")
        }
    }
}

@Composable
private fun ColumnScope.LanguageOptions(vm: SetupViewModel) {
    when (val s = vm.languages) {
        UiState.Loading -> Box(Modifier.fillMaxWidth().height(240.dp)) { LoadingBox() }
        is UiState.Error -> Box(Modifier.fillMaxWidth().height(320.dp)) { ErrorBox(s.message, onRetry = { vm.loadLanguages() }) }
        is UiState.Success -> s.data.forEach { l ->
            OptionCard(languageLabel(l.name, l.code), null, vm.language?.code == l.code) { vm.pickLanguage(l) }
        }
    }
}

@Composable
private fun ReminderStep(goal: DailyGoal, saving: Boolean, onBack: () -> Unit, onEnable: () -> Unit, onSkip: () -> Unit) {
    val defaultTime = "%02d.00".format(LearningPreferences.DEFAULT_REMINDER_HOUR)
    Column(Modifier.fillMaxSize().background(C.PrimarySoft).statusBarsPadding().navigationBarsPadding()) {
        SetupHeader(STEPS - 1, onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = D.ScreenMargin),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(16.dp))
            GaruWithBell(Modifier.size(200.dp))
            Spacer(Modifier.height(16.dp))
            Text("Biar Garu bisa mengingatkanmu", style = T.H2, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                "Garu ingatkan tiap hari pukul $defaultTime. Tanpa spam.",
                style = T.Body, color = C.TextSecondary, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            NotificationPreview(goal, defaultTime)
        }
        Column(Modifier.padding(D.ScreenMargin), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NusakaButton("Nyalakan pengingat", onClick = onEnable, loading = saving)
            NusakaButton("Nanti saja", onClick = onSkip, style = ButtonStyle.Ghost, enabled = !saving)
        }
    }
}

@Composable
private fun NotificationPreview(goal: DailyGoal, time: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(D.RadiusLg)).background(C.Surface).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(colorResource(R.color.ic_launcher_background)),
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(R.drawable.ic_launcher_art), contentDescription = null, modifier = Modifier.size(40.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row {
                Text("Nusaka", style = T.Caption, color = C.TextSecondary, modifier = Modifier.weight(1f))
                Text(time, style = T.Caption, color = C.TextSecondary)
            }
            Text("Jaga beruntunmu! 🔥", style = T.Label)
            Text("Luangkan ${goal.minutes} menit bareng Garu hari ini.", style = T.Caption, color = C.TextPrimary)
        }
    }
}
