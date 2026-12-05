package com.nusaka.app.feature.learning

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.core.model.InsufficientEnergyException
import com.nusaka.app.core.model.StreakWeek
import com.nusaka.app.core.model.WeekDay
import com.nusaka.app.core.storage.PreferencesRepository
import com.nusaka.app.core.system.SpeechPlayer
import com.nusaka.app.feature.profile.Achievement
import com.nusaka.app.feature.profile.User
import com.nusaka.app.feature.profile.UserRepository
import com.nusaka.app.feature.shop.ShopItem
import com.nusaka.app.feature.shop.ShopItemType
import com.nusaka.app.feature.shop.ShopRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class LessonPhase { Loading, Error, NoEnergy, Playing, Submitting, Result, Streak, UnitDone }

data class PlayingState(
    val current: Exercise,
    val progress: Float,
    val step: Int,
    val feedback: Boolean? = null,
    val retry: Boolean = false,
    val combo: Int = 0,
)

data class LessonPlace(val unitOrder: Int, val unitTitle: String, val totalInUnit: Int, val nextUnitTitle: String?)

@HiltViewModel
class LessonViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val learning: LearningRepository,
    private val users: UserRepository,
    private val prefs: PreferencesRepository,
    private val shop: ShopRepository,
    private val speech: SpeechPlayer,
) : ViewModel() {
    private val lessonId: String = checkNotNull(savedStateHandle["lessonId"])

    var phase by mutableStateOf(LessonPhase.Loading); private set
    var error by mutableStateOf<String?>(null); private set
    var playing by mutableStateOf<PlayingState?>(null); private set

    var title by mutableStateOf(""); private set
    var place by mutableStateOf<LessonPlace?>(null); private set
    var isReplay by mutableStateOf(false); private set

    var result by mutableStateOf<LessonResult?>(null); private set
    var accuracy by mutableStateOf(100); private set
    var durationMs by mutableStateOf(0L); private set
    var xpEarned by mutableStateOf(0); private set
    var week by mutableStateOf<List<WeekDay>>(emptyList()); private set
    var newBadges by mutableStateOf<List<Achievement>>(emptyList()); private set

    var energy by mutableStateOf(0); private set
    var gems by mutableStateOf(0); private set
    var refill by mutableStateOf<ShopItem?>(null); private set
    var buying by mutableStateOf(false); private set

    private var session: LessonSession? = null
    private val queue = ArrayDeque<Exercise>()
    private val submitted = mutableListOf<SubmittedAnswer>()
    private var correctCount = 0
    private var resolvedCount = 0
    private var mistakesCount = 0
    private var startedAt = 0L

    private var before: User? = null
    private var unitDoneBefore = false
    private var showStreak = false
    private var showUnit = false
    private var finishFailed = false

    init { start() }

    fun start() = viewModelScope.launch {
        finishFailed = false
        phase = LessonPhase.Loading; error = null
        coroutineScope {
            val profile = async { users.getProfile().getOrNull() }
            val code = prefs.current().languageCode ?: learning.getLanguages().getOrNull()?.firstOrNull()?.code
            val path = async { code?.let { learning.getPath(it).getOrNull() } }
            val started = learning.startLesson(lessonId)
            before = profile.await()
            path.await()?.let { readPlace(it) }
            started.fold(
                onSuccess = { s ->
                    session = s; title = s.title; isReplay = s.isReplay
                    begin()
                },
                onFailure = { e ->
                    if (e is InsufficientEnergyException) loadRefill()
                    else { error = e.message ?: "Gagal memulai pelajaran"; phase = LessonPhase.Error }
                },
            )
        }
    }

    private fun readPlace(path: LearningPath) {
        val units = path.units.sortedBy { it.order }
        val ui = units.indexOfFirst { u -> u.chapters.any { c -> c.lessons.any { it.id == lessonId } } }
        if (ui < 0) return
        val unit = units[ui]
        val lessons = unit.chapters.sortedBy { it.order }.flatMap { c -> c.lessons.sortedBy { it.order } }
        unitDoneBefore = lessons.all { it.isCompleted }
        place = LessonPlace(
            unitOrder = unit.order, unitTitle = cleanUnitTitle(unit.title),
            totalInUnit = lessons.size,
            nextUnitTitle = units.getOrNull(ui + 1)?.let { cleanUnitTitle(it.title) },
        )
    }

    private suspend fun loadRefill() {
        val u = before ?: users.getProfile().getOrNull()
        energy = u?.stats?.energy ?: 0; gems = u?.stats?.gems ?: 0
        val packs = shop.getItems().getOrNull()?.filter { it.type == ShopItemType.ENERGY }.orEmpty()
        refill = packs.filter { it.price <= gems }.minByOrNull { it.price } ?: packs.minByOrNull { it.price }
        phase = LessonPhase.NoEnergy
    }

    fun buyRefill() {
        val item = refill ?: return
        buying = true
        viewModelScope.launch {
            shop.purchase(item.id).fold(
                onSuccess = { start() },
                onFailure = { error = it.message },
            )
            buying = false
        }
    }

    fun begin() {
        val s = session ?: return
        playing = null
        queue.clear(); queue.addAll(s.exercises)
        submitted.clear(); missed.clear(); correctCount = 0; resolvedCount = 0; mistakesCount = 0; combo = 0
        startedAt = System.currentTimeMillis()
        showCurrent()
    }

    private val missed = mutableSetOf<String>()
    private var combo = 0

    private fun showCurrent() {
        val total = session?.exercises?.size ?: return
        val current = queue.firstOrNull() ?: return finish()
        playing = PlayingState(current, resolvedCount / total.toFloat(), (playing?.step ?: 0) + 1,
            retry = current.id in missed, combo = combo)
        phase = LessonPhase.Playing
    }

    fun check(answer: ExerciseAnswer) {
        val p = playing ?: return
        if (p.feedback != null) return
        val ok = AnswerChecker.isCorrect(p.current, answer)
        submitted += SubmittedAnswer(p.current.id, answer)
        queue.removeFirst()
        if (ok) {
            correctCount++
            resolvedCount++
        } else {
            mistakesCount++
            if (!p.retry) {
                queue.addLast(p.current)
                missed += p.current.id
            } else {
                resolvedCount++
            }
        }
        combo = if (ok) combo + 1 else 0
        val total = session?.exercises?.size ?: 1
        playing = p.copy(feedback = ok, progress = resolvedCount / total.toFloat(), combo = combo)
    }

    fun next() = showCurrent()

    fun speak(text: String) = speech.speak(text)

    fun retry() {
        if (finishFailed) finish() else start()
    }

    private fun finish() {
        val s = session ?: return
        finishFailed = false
        phase = LessonPhase.Submitting
        viewModelScope.launch {
            learning.finishLesson(s.attemptId, mistakes = mistakesCount).fold(
                onSuccess = { r -> afterFinish(s, r) },
                onFailure = {
                    finishFailed = true
                    error = it.message ?: "Gagal menyimpan hasil"
                    phase = LessonPhase.Error
                },
            )
        }
    }

    private suspend fun afterFinish(s: LessonSession, r: LessonResult) = coroutineScope {
        val profile = async { users.getProfile().getOrNull() }
        val path = if (unitDoneBefore) null else async {
            val code = prefs.current().languageCode ?: learning.getLanguages().getOrNull()?.firstOrNull()?.code
            code?.let { learning.getPath(it).getOrNull() }
        }
        result = r
        accuracy = if (submitted.isEmpty()) 100 else (correctCount * 100) / submitted.size
        durationMs = System.currentTimeMillis() - startedAt
        xpEarned = r.xpEarned

        val streakBefore = before?.stats?.currentStreak ?: r.stats.currentStreak
        showStreak = r.stats.currentStreak > streakBefore
        week = StreakWeek.of(LocalDate.now(), r.stats.currentStreak, LocalDate.now()).orEmpty()

        val after = profile.await()
        val oldCodes = before?.achievements?.map { it.code }?.toSet().orEmpty()
        newBadges = after?.achievements?.filter { it.code !in oldCodes }.orEmpty()

        val unitNow = path?.await()?.units?.firstOrNull { u -> u.chapters.any { c -> c.lessons.any { it.id == lessonId } } }
        showUnit = !unitDoneBefore && unitNow?.chapters?.all { c -> c.lessons.all { it.isCompleted } } == true
        phase = LessonPhase.Result
    }

    fun continueAfterResult(): Boolean {
        when {
            phase == LessonPhase.Result && showStreak -> phase = LessonPhase.Streak
            (phase == LessonPhase.Result || phase == LessonPhase.Streak) && showUnit -> phase = LessonPhase.UnitDone
            else -> return false
        }
        return true
    }

    override fun onCleared() { speech.stop() }
}

internal fun Exercise.correctAnswerText(): String = when (this) {
    is Exercise.MultipleChoice -> options.firstOrNull { it.id == correctOptionId }?.text.orEmpty()
    is Exercise.Translation -> acceptedAnswers.firstOrNull().orEmpty()
    is Exercise.FillBlank -> acceptedAnswers.firstOrNull().orEmpty()
    is Exercise.WordOrder -> correctTokenIds.mapNotNull { id -> tokens.firstOrNull { it.id == id }?.text }.joinToString(" ")
    is Exercise.Matching -> pairs.joinToString(", ") { p ->
        "${left.firstOrNull { it.id == p.leftId }?.text} = ${right.firstOrNull { it.id == p.rightId }?.text}"
    }
}
