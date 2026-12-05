package com.nusaka.app.core.system

import android.content.Context
import android.speech.tts.TextToSpeech
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

interface SpeechPlayer {
    fun speak(text: String)
    fun speakWord(word: String, languageCode: String)
    fun stop()
}

@Singleton
class TtsSpeechPlayer @Inject constructor(@ApplicationContext private val context: Context) : SpeechPlayer {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: (() -> Unit)? = null

    private fun withEngine(action: (TextToSpeech) -> Unit) {
        val engine = tts
        if (ready && engine != null) {
            action(engine)
            return
        }
        pending = { tts?.let(action) }
        if (engine != null) return
        tts = TextToSpeech(context) { status ->
            if (status != TextToSpeech.SUCCESS) {
                tts = null
                pending = null
                return@TextToSpeech
            }
            ready = true
            pending?.invoke()
            pending = null
        }
    }

    override fun speak(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        withEngine { engine ->
            val id = Locale("id", "ID")
            if (engine.isLanguageAvailable(id) >= TextToSpeech.LANG_AVAILABLE) engine.language = id
            engine.setPitch(1f)
            engine.setSpeechRate(0.95f)
            engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "speak")
        }
    }

    override fun speakWord(word: String, languageCode: String) {
        val clean = word.trim()
        if (clean.isEmpty()) return
        withEngine { engine ->
            val iso = languageCode.trim().lowercase()
            val resolved = if (iso.isEmpty()) "id"
            else Locale.getISOLanguages().firstOrNull { runCatching { Locale(it).isO3Language == iso }.getOrDefault(false) } ?: iso
            val target = Locale(resolved, "ID")
            val locale = if (engine.isLanguageAvailable(target) >= TextToSpeech.LANG_AVAILABLE) target else Locale("id", "ID")
            if (engine.isLanguageAvailable(locale) >= TextToSpeech.LANG_AVAILABLE) engine.language = locale
            engine.setPitch(1f)
            engine.setSpeechRate(0.8f)
            engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "word")
        }
    }

    override fun stop() {
        pending = null
        tts?.stop()
    }
}
