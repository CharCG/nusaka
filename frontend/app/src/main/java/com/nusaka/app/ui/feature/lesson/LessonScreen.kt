package com.nusaka.app.ui.feature.lesson

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nusaka.app.domain.model.Exercise
import com.nusaka.app.domain.model.ExerciseAnswer
import com.nusaka.app.domain.model.MatchPair
import com.nusaka.app.ui.common.*
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaDimens as D
import com.nusaka.app.ui.theme.NusakaType as T

@Composable
fun LessonScreen(onClose: () -> Unit, onOpenShop: () -> Unit, vm: LessonViewModel = hiltViewModel()) {
    var confirmQuit by remember { mutableStateOf(false) }
    BackHandler(enabled = vm.phase == LessonPhase.Playing) { confirmQuit = true }

    if (confirmQuit) {
        NusakaDialog(
            title = "Keluar dari pelajaran?",
            message = "Jawabanmu di pelajaran ini belum tersimpan. Energi yang sudah dipakai tidak kembali.",
            icon = NusakaIcons.Close,
            confirmText = "Keluar", confirmStyle = ButtonStyle.Danger, onConfirm = { confirmQuit = false; onClose() },
            dismissText = "Lanjut belajar", onDismiss = { confirmQuit = false },
        )
    }

    val after = { if (!vm.continueAfterResult()) onClose() }
    AnimatedContent(
        targetState = vm.phase,
        transitionSpec = { fadeIn(tween(220, delayMillis = 60)) togetherWith fadeOut(tween(120)) },
        label = "lesson-phase",
        modifier = Modifier.fillMaxSize().background(C.Page),
    ) { phase ->
        when (phase) {
            LessonPhase.Loading, LessonPhase.Submitting -> LessonLoading(if (phase == LessonPhase.Submitting) "Menyimpan hasilmu…" else "Garu sedang menyiapkan pelajaranmu…")
            LessonPhase.Error -> Column(Modifier.fillMaxSize().statusBarsPadding()) {
                NusakaIconButton(NusakaIcons.Close, "Tutup", onClose, Modifier.padding(start = 8.dp, top = 8.dp))
                ErrorBox(vm.error ?: "Terjadi kesalahan", onRetry = { vm.retry() })
            }
            LessonPhase.NoEnergy -> NoEnergyView(vm, onClose, onOpenShop)
            LessonPhase.Playing -> vm.playing?.let { PlayingView(it, vm, onQuit = { confirmQuit = true }) }
            LessonPhase.Result -> ResultView(vm, onContinue = after)
            LessonPhase.Streak -> StreakView(vm, onContinue = after)
            LessonPhase.UnitDone -> UnitDoneView(vm, onContinue = onClose)
        }
    }
}

private val Praise = listOf("Mantap!", "Hebat!", "Benar sekali!", "Keren!", "Sip!")

private fun praise(combo: Int, step: Int) =
    if (combo >= 3) "${Praise[step % Praise.size].dropLast(1)}! $combo benar berturut-turut" else Praise[step % Praise.size]

private fun spokenWord(prompt: String) = Regex("\"([^\"]+)\"").find(prompt)?.groupValues?.get(1)

@Composable
private fun PlayingView(s: PlayingState, vm: LessonViewModel, onQuit: () -> Unit) {
    var answer by remember(s.step) { mutableStateOf<ExerciseAnswer?>(null) }
    val garu = rememberGaruController()
    LaunchedEffect(s.step, s.feedback) {
        when (s.feedback) {
            true -> garu.play(GaruAction.Happy)
            false -> garu.play(GaruAction.Sad)
            null -> Unit
        }
    }
    val progress by animateFloatAsState(s.progress, tween(400), label = "lesson-progress")

    Column(Modifier.fillMaxSize().background(C.Page).statusBarsPadding().imePadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = D.ScreenMargin, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NusakaIconButton(NusakaIcons.Close, "Keluar dari pelajaran", onQuit)
            Spacer(Modifier.width(4.dp))
            NusakaProgressBar(progress, Modifier.weight(1f))
        }

        AnimatedContent(
            targetState = s,
            contentKey = { it.step },
            transitionSpec = {
                (slideInHorizontally(tween(260)) { it / 5 } + fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(200)) { -it / 5 } + fadeOut(tween(160)))
            },
            label = "lesson-step",
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { state ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(start = D.ScreenMargin, end = D.ScreenMargin, top = 24.dp, bottom = 24.dp),
            ) {
                if (state.retry) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
                        NIcon(NusakaIcons.Replay10, size = 16.dp, tint = C.DangerText)
                        Spacer(Modifier.width(6.dp))
                        Text("KESALAHAN SEBELUMNYA", style = T.CaptionBold, color = C.DangerText)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(state.current.prompt, style = T.H3, modifier = Modifier.weight(1f).semantics { heading() })
                    spokenWord(state.current.prompt)?.let { w ->
                        NusakaIconButton(NusakaIcons.Volume, "Dengarkan \"$w\"", { vm.speak(w) }, tint = C.SecondaryText)
                    }
                }
                Spacer(Modifier.height(20.dp))

                state.current.sourceText()?.let { source ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GaruAnimated(Modifier.size(88.dp), controller = garu, tapAction = GaruAction.Jump)
                        Spacer(Modifier.width(8.dp))
                        SpeechBubble(source, Modifier.weight(1f))
                        NusakaIconButton(NusakaIcons.Volume, "Dengarkan kalimat", { vm.speak(source) }, tint = C.SecondaryText)
                    }
                    Spacer(Modifier.height(20.dp))
                }

                val locked = state.feedback != null
                key(state.step) {
                    when (val ex = state.current) {
                        is Exercise.MultipleChoice -> MultipleChoiceInput(ex, locked, state.feedback) { answer = it }
                        is Exercise.Translation -> TextInput(locked) { answer = it }
                        is Exercise.FillBlank -> TextInput(locked) { answer = it }
                        is Exercise.WordOrder -> WordOrderInput(ex, locked) { answer = it }
                        is Exercise.Matching -> MatchingInput(ex, locked) { answer = it }
                    }
                }
            }
        }

        AnimatedContent(
            targetState = s.feedback,
            transitionSpec = { slideInVertically(tween(220)) { it } + fadeIn(tween(160)) togetherWith fadeOut(tween(100)) },
            label = "lesson-feedback",
        ) { feedback ->
            if (feedback == null) {
                Column(Modifier.fillMaxWidth().background(C.Page)) {
                    Box(Modifier.fillMaxWidth().height(2.dp).background(C.Border))
                    NusakaButton(
                        "Periksa",
                        onClick = { answer?.let(vm::check) },
                        enabled = answer != null,
                        modifier = Modifier.navigationBarsPadding().padding(D.ScreenMargin),
                    )
                }
            } else {
                FeedbackBar(
                    correct = feedback,
                    correctAnswer = if (feedback) null else s.current.correctAnswerText(),
                    onContinue = vm::next,
                    title = if (feedback) praise(s.combo, s.step) else "Kurang tepat",
                )
            }
        }
    }
}

private fun Exercise.sourceText(): String? = when (this) {
    is Exercise.Translation -> text
    is Exercise.FillBlank -> sentence
    else -> null
}

@Composable
private fun MultipleChoiceInput(ex: Exercise.MultipleChoice, locked: Boolean, feedback: Boolean?, onAnswer: (ExerciseAnswer?) -> Unit) {
    var selected by remember { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ex.options.forEach { o ->
            val state = when {
                feedback != null && o.id == ex.correctOptionId -> ChoiceState.Correct
                feedback == false && o.id == selected -> ChoiceState.Wrong
                o.id == selected -> ChoiceState.Selected
                else -> ChoiceState.Idle
            }
            ChoiceTile(
                o.text, state,
                onClick = if (locked) null else ({ selected = o.id; onAnswer(ExerciseAnswer.Choice(o.id)) }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TextInput(locked: Boolean, onAnswer: (ExerciseAnswer?) -> Unit) {
    var text by remember { mutableStateOf("") }
    NusakaTextField(
        label = "Jawabanmu",
        value = text,
        onValueChange = { text = it; onAnswer(if (it.isBlank()) null else ExerciseAnswer.Text(it)) },
        placeholder = "Tulis jawabanmu…",
        enabled = !locked,
        minLines = 3,
        keyboardType = KeyboardType.Text,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordOrderInput(ex: Exercise.WordOrder, locked: Boolean, onAnswer: (ExerciseAnswer?) -> Unit) {
    var picked by remember { mutableStateOf(listOf<String>()) }
    fun update(list: List<String>) { picked = list; onAnswer(if (list.size == ex.tokens.size) ExerciseAnswer.Order(list) else null) }
    val byId = ex.tokens.associateBy { it.id }

    Box(Modifier.fillMaxWidth().height(2.dp).background(C.Border))
    FlowRow(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        picked.forEach { id ->
            ChoiceTile(byId.getValue(id).text, ChoiceState.Idle, onClick = if (locked) null else ({ update(picked - id) }), compact = true)
        }
    }
    Box(Modifier.fillMaxWidth().height(2.dp).background(C.Border))
    Spacer(Modifier.height(24.dp))

    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ex.tokens.forEach { t ->
            if (t.id in picked) {
                Box {
                    ChoiceTile(t.text, ChoiceState.Idle, onClick = null, compact = true, modifier = Modifier.alpha(0f))
                    Box(
                        Modifier.matchParentSize().padding(bottom = D.Depth)
                            .clip(RoundedCornerShape(D.RadiusMd)).background(C.Subtle),
                    )
                }
            } else {
                ChoiceTile(t.text, ChoiceState.Idle, onClick = if (locked) null else ({ update(picked + t.id) }), compact = true)
            }
        }
    }
}

@Composable
private fun MatchingInput(ex: Exercise.Matching, locked: Boolean, onAnswer: (ExerciseAnswer?) -> Unit) {
    var pairs by remember { mutableStateOf(mapOf<String, String>()) }
    var selectedLeft by remember { mutableStateOf<String?>(null) }

    fun emit() = onAnswer(if (pairs.size == ex.left.size) ExerciseAnswer.Pairs(pairs.map { MatchPair(it.key, it.value) }) else null)

    fun pickLeft(leftId: String) {
        if (leftId in pairs) { pairs = pairs - leftId; emit() }
        selectedLeft = leftId
    }

    fun pickRight(rightId: String) {
        val left = selectedLeft ?: return
        pairs = pairs.filterValues { it != rightId } + (left to rightId)
        selectedLeft = null
        emit()
    }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ex.left.forEach { l ->
                val state = when {
                    selectedLeft == l.id -> ChoiceState.Selected
                    l.id in pairs -> ChoiceState.Matched
                    else -> ChoiceState.Idle
                }
                ChoiceTile(l.text, state, onClick = if (locked) null else ({ pickLeft(l.id) }),
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ex.right.forEach { r ->
                val matched = r.id in pairs.values
                ChoiceTile(
                    r.text, if (matched) ChoiceState.Matched else ChoiceState.Idle,
                    onClick = if (locked || selectedLeft == null) null else ({ pickRight(r.id) }),
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                )
            }
        }
    }
}
