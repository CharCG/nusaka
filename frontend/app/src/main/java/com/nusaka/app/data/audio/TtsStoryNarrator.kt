package com.nusaka.app.data.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.nusaka.app.data.local.nusakaDataStore
import com.nusaka.app.domain.model.Narration
import com.nusaka.app.domain.model.NarratorVoice
import com.nusaka.app.domain.model.StoryContent
import com.nusaka.app.domain.model.StoryPage
import com.nusaka.app.domain.repository.StoryNarrator
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TtsStoryNarrator @Inject constructor(@ApplicationContext private val context: Context) : StoryNarrator {
    private data class Preset(val pitch: Float, val rate: Float, val pauseMs: Long, val voices: List<String>)

    private fun NarratorVoice.preset() = when (this) {
        NarratorVoice.Ceria -> Preset(pitch = 1.3f, rate = 1.05f, pauseMs = 150, voices = listOf("dfz", "idc"))
        NarratorVoice.Pendongeng -> Preset(pitch = 0.85f, rate = 0.85f, pauseMs = 650, voices = listOf("idd", "ide"))
        NarratorVoice.Tenang -> Preset(pitch = 1.0f, rate = 0.92f, pauseMs = 300, voices = listOf("idc", "dfz"))
    }

    private val _state = MutableStateFlow(Narration())
    override val state: StateFlow<Narration> = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val voiceKey = stringPreferencesKey("narrator_voice")

    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: (() -> Unit)? = null
    private var voices: List<Voice> = emptyList()

    @Volatile private var generation = 0

    private val s get() = _state.value
    private fun pageText(page: Int) = s.story?.pages?.getOrNull(page)?.content.orEmpty()

    init {
        scope.launch {
            val saved = context.nusakaDataStore.data.first()[voiceKey]
            NarratorVoice.entries.firstOrNull { it.name == saved }?.let { v -> _state.update { it.copy(voice = v) } }
        }
    }

    private fun msFor(chars: Int) = (chars * 1000L / CHARS_PER_SECOND)
    private fun charsBefore(page: Int) = s.story?.pages?.take(page)?.sumOf { it.content.length } ?: 0
    private fun totalChars(n: Narration) =
        if (n.wholeStory) n.story?.pages?.sumOf { it.content.length } ?: 0 else n.story?.pages?.getOrNull(n.page)?.content?.length ?: 0

    private fun position(page: Int, char: Int) = msFor((if (s.wholeStory) charsBefore(page) else 0) + char)

    private fun withEngine(action: () -> Unit) {
        if (ready) { action(); return }
        pending = action
        if (tts != null) return
        tts = TextToSpeech(context) { status ->
            if (status != TextToSpeech.SUCCESS) {
                tts = null
                _state.update { it.copy(isPlaying = false, error = "Suara pembaca belum tersedia di HP ini.") }
                return@TextToSpeech
            }
            val engine = tts ?: return@TextToSpeech
            val id = Locale("id", "ID")
            if (engine.isLanguageAvailable(id) >= TextToSpeech.LANG_AVAILABLE) engine.language = id
            voices = runCatching {
                engine.voices.orEmpty()
                    .filter { (it.locale.language == "in" || it.locale.language == "id") && !it.isNetworkConnectionRequired &&
                        TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features }
                    .sortedBy { it.name }
            }.getOrDefault(emptyList())
            engine.setOnUtteranceProgressListener(listener)
            ready = true
            pending?.invoke(); pending = null
        }
    }

    private fun applyVoice(engine: TextToSpeech) {
        val p = s.voice.preset()
        val voice = p.voices.firstNotNullOfOrNull { id -> voices.firstOrNull { "-x-$id-" in it.name } } ?: voices.firstOrNull()
        voice?.let { runCatching { engine.voice = it } }
        engine.setPitch(p.pitch)
        engine.setSpeechRate(p.rate * s.speed)
    }

    private fun parse(id: String?): Triple<Int, Int, Boolean>? {
        val parts = id?.split(':') ?: return null
        if (parts.size != 3) return null
        return Triple(parts[0].toIntOrNull() ?: return null, parts[1].toIntOrNull() ?: return null, parts[2] == "1")
    }

    private val listener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {}

        override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
            val (gen, offset) = parse(utteranceId) ?: return
            if (gen != generation) return
            val a = offset + start; val b = offset + end
            _state.update { it.copy(spokenStart = a, spokenEnd = b, positionMs = position(it.page, a)) }
        }

        override fun onDone(utteranceId: String?) {
            val (gen, _, last) = parse(utteranceId) ?: return
            if (gen != generation || !last) return
            val n = s
            val story = n.story ?: return
            if (n.wholeStory && n.page < story.pages.lastIndex) {
                speakFrom(n.page + 1, 0)
            } else {
                generation++
                _state.update {
                    val len = pageText(it.page).length
                    it.copy(isPlaying = false, isFinished = it.wholeStory, spokenStart = len, spokenEnd = len, positionMs = it.durationMs)
                }
            }
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) {
            val (gen) = parse(utteranceId) ?: return
            if (gen != generation) return
            generation++
            _state.update { it.copy(isPlaying = false, error = "Garu gagal membacakan cerita. Coba lagi ya.") }
        }
    }

    private fun speakFrom(page: Int, char: Int) {
        val text = pageText(page)
        val start = wordStart(text, char.coerceIn(0, (text.length - 1).coerceAtLeast(0)))
        val gen = ++generation
        _state.update {
            it.copy(page = page, isPlaying = true, isFinished = false, spokenStart = start, spokenEnd = start,
                positionMs = position(page, start), error = null)
        }
        withEngine {
            val engine = tts ?: return@withEngine
            if (gen != generation) return@withEngine
            applyVoice(engine)
            val pause = s.voice.preset().pauseMs
            val chunks = sentences(text, start)
            engine.stop()
            chunks.forEachIndexed { i, r ->
                val last = i == chunks.lastIndex
                engine.speak(text.substring(r), TextToSpeech.QUEUE_ADD, null, "$gen:${r.first}:${if (last) 1 else 0}")
                if (!last && pause > 0) engine.playSilentUtterance(pause, TextToSpeech.QUEUE_ADD, "$gen:-1:0")
            }
        }
    }

    private fun sentences(text: String, from: Int): List<IntRange> {
        val out = mutableListOf<IntRange>()
        var start = from
        Regex("(?<=[.!?\"])\\s+").findAll(text, from).forEach { m ->
            if (m.range.first > start) out += start until m.range.first
            start = m.range.last + 1
        }
        if (start < text.length) out += start until text.length
        return out.ifEmpty { listOf(from until text.length) }
    }

    private fun wordStart(text: String, i: Int): Int {
        var k = i
        while (k > 0 && !text[k - 1].isWhitespace()) k--
        return k
    }

    private fun halt() { generation++; tts?.stop() }

    override fun play(story: StoryContent, page: Int, wholeStory: Boolean) {
        halt()
        _state.value = Narration(story = story, page = page, wholeStory = wholeStory, speed = s.speed, voice = s.voice).let {
            it.copy(durationMs = msFor(totalChars(it)))
        }
        speakFrom(page, 0)
    }

    override fun pause() {
        if (!s.isPlaying) return
        halt()
        _state.update { it.copy(isPlaying = false) }
    }

    override fun resume() {
        val n = s
        if (n.story == null || n.isPlaying) return
        if (n.isFinished || n.spokenStart >= pageText(n.page).length) speakFrom(if (n.wholeStory) 0 else n.page, 0)
        else speakFrom(n.page, n.spokenStart)
    }

    override fun seekBy(seconds: Int) {
        val n = s
        if (n.story == null) return
        val target = n.spokenStart + seconds * CHARS_PER_SECOND
        val len = pageText(n.page).length
        when {
            target >= len && n.wholeStory && n.page < n.story.pages.lastIndex -> move(n.page + 1, 0)
            target < 0 && n.wholeStory && n.page > 0 -> move(n.page - 1, (pageText(n.page - 1).length + target).coerceAtLeast(0))
            else -> move(n.page, target.coerceIn(0, (len - 1).coerceAtLeast(0)))
        }
    }

    override fun seekTo(fraction: Float) {
        val n = s
        val story = n.story ?: return
        var chars = (totalChars(n) * fraction.coerceIn(0f, 1f)).toInt()
        if (!n.wholeStory) { move(n.page, chars); return }
        for ((i, p) in story.pages.withIndex()) {
            if (chars < p.content.length || i == story.pages.lastIndex) { move(i, chars.coerceAtMost(p.content.length - 1)); return }
            chars -= p.content.length
        }
    }

    override fun goToPage(page: Int) {
        val story = s.story ?: return
        move(page.coerceIn(0, story.pages.lastIndex), 0)
    }

    private fun move(page: Int, char: Int) {
        if (s.isPlaying) { speakFrom(page, char); return }
        val text = pageText(page)
        val start = wordStart(text, char.coerceIn(0, (text.length - 1).coerceAtLeast(0)))
        _state.update { it.copy(page = page, isFinished = false, spokenStart = start, spokenEnd = start, positionMs = position(page, start)) }
    }

    override fun setSpeed(speed: Float) {
        _state.update { it.copy(speed = speed) }
        if (s.isPlaying) speakFrom(s.page, s.spokenStart)
    }

    override fun setVoice(voice: NarratorVoice) {
        _state.update { it.copy(voice = voice) }
        scope.launch { context.nusakaDataStore.edit { it[voiceKey] = voice.name } }
        if (s.isPlaying) speakFrom(s.page, s.spokenStart)
    }

    override fun speak(text: String) {
        if (text.isBlank()) return
        play(StoryContent("speak", "", "", "", listOf(StoryPage("p", 1, text))), 0, wholeStory = false)
    }

    override fun speakWord(word: String, languageCode: String) {
        val w = word.trim()
        if (w.isEmpty()) return
        halt()
        _state.value = Narration(speed = s.speed, voice = s.voice)
        withEngine {
            val engine = tts ?: return@withEngine
            val own = when (languageCode) { "jav" -> Locale("jv", "ID"); "sun" -> Locale("su", "ID"); else -> null }
            if (own != null && engine.isLanguageAvailable(own) >= TextToSpeech.LANG_AVAILABLE) engine.language = own
            else applyVoice(engine)
            engine.setPitch(1f)
            engine.setSpeechRate(0.8f)
            engine.speak(w, TextToSpeech.QUEUE_FLUSH, null, "word")
        }
    }

    override fun stop() {
        halt()
        _state.value = Narration(speed = s.speed, voice = s.voice)
    }

    private companion object {
        const val CHARS_PER_SECOND = 15
    }
}
