package app.lingotranslate.dev.util

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.lingotranslate.core.model.Language
import java.util.Locale

enum class TtsError { INIT_FAILED, UNSUPPORTED_LANGUAGE, UNAVAILABLE }

/**
 * Thin wrapper around the system TextToSpeech engine (no Google Play Services required).
 * Initialisation is asynchronous: a request made while starting is queued and spoken on success.
 */
class TtsController(context: Context) {

    private data class PendingSpeech(
        val text: String,
        val language: Language,
        val onError: (TtsError) -> Unit
    )

    private val appContext = context.applicationContext
    private var engine: TextToSpeech? = null
    private var ready = false
    private var failed = false
    private var pending: PendingSpeech? = null

    private val initListener = TextToSpeech.OnInitListener { status ->
        if (status == TextToSpeech.SUCCESS) {
            ready = true
            failed = false
            pending?.let { speakNow(it) }
        } else {
            ready = false
            failed = true
            pending?.let { it.onError(TtsError.INIT_FAILED) }
        }
        pending = null
    }

    fun speak(text: String, language: Language, onError: (TtsError) -> Unit) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val request = PendingSpeech(trimmed, language, onError)
        if (failed) {
            runCatching { engine?.shutdown() }
            engine = null
            ready = false
            failed = false
        }
        val current = engine
        when {
            current == null -> {
                pending = request
                try {
                    engine = TextToSpeech(appContext, initListener)
                } catch (e: Exception) {
                    failed = true
                    pending = null
                    onError(TtsError.UNAVAILABLE)
                }
            }
            !ready -> pending = request
            else -> speakNow(request)
        }
    }

    private fun speakNow(request: PendingSpeech) {
        val tts = engine
        if (tts == null) {
            request.onError(TtsError.UNAVAILABLE)
            return
        }
        val locale = when (request.language) {
            Language.AUTO -> Locale.getDefault()
            Language.ZH -> Locale.SIMPLIFIED_CHINESE
            Language.EN -> Locale.US
            Language.JA -> Locale.JAPANESE
            Language.KO -> Locale.KOREAN
            Language.FR -> Locale.FRENCH
            Language.DE -> Locale.GERMAN
            Language.ES -> Locale("es", "ES")
            Language.RU -> Locale("ru", "RU")
        }
        val availability = try {
            tts.isLanguageAvailable(locale)
        } catch (e: Exception) {
            TextToSpeech.LANG_NOT_SUPPORTED
        }
        if (availability == TextToSpeech.LANG_MISSING_DATA || availability == TextToSpeech.LANG_NOT_SUPPORTED) {
            if (request.language == Language.ZH) {
                val fallback = try {
                    tts.isLanguageAvailable(Locale.CHINESE)
                } catch (e: Exception) {
                    TextToSpeech.LANG_NOT_SUPPORTED
                }
                if (fallback == TextToSpeech.LANG_MISSING_DATA || fallback == TextToSpeech.LANG_NOT_SUPPORTED) {
                    request.onError(TtsError.UNSUPPORTED_LANGUAGE)
                    return
                }
                tts.language = Locale.CHINESE
            } else {
                request.onError(TtsError.UNSUPPORTED_LANGUAGE)
                return
            }
        } else {
            tts.language = locale
        }
        tts.setSpeechRate(0.95f)
        val result = try {
            tts.speak(request.text, TextToSpeech.QUEUE_FLUSH, null, "lingo-${System.nanoTime()}")
        } catch (e: Exception) {
            TextToSpeech.ERROR
        }
        if (result == TextToSpeech.ERROR) {
            request.onError(TtsError.UNAVAILABLE)
        }
    }

    fun stop() {
        runCatching { if (ready) engine?.stop() }
    }

    fun shutdown() {
        pending = null
        ready = false
        runCatching {
            engine?.stop()
            engine?.shutdown()
        }
        engine = null
    }
}

@Composable
fun rememberTtsController(): TtsController {
    val context = LocalContext.current.applicationContext
    val controller = remember { TtsController(context) }
    DisposableEffect(Unit) {
        onDispose { controller.shutdown() }
    }
    return controller
}
