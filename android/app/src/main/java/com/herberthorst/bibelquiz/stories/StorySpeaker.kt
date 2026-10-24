package com.herberthorst.bibelquiz.stories

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/** Liest Texte mit der Sprachausgabe des Geräts vor (deutsche Stimme). */
class StorySpeaker(context: Context) : TextToSpeech.OnInitListener {
    private val main = Handler(Looper.getMainLooper())
    private val tts = TextToSpeech(context.applicationContext, this)
    private var ready = false
    private var pending: String? = null

    /** Läuft gerade eine Ausgabe? (für das Lautsprecher-Symbol) */
    var speaking by mutableStateOf(false)
        private set

    /** false, wenn das Gerät keine Sprachausgabe hat. */
    var available by mutableStateOf(true)
        private set

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            main.post { available = false }
            return
        }
        val result = tts.setLanguage(Locale.GERMAN)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) tts.setLanguage(Locale.getDefault())
        tts.setSpeechRate(0.95f)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                main.post { speaking = true }
            }

            override fun onDone(utteranceId: String?) {
                main.post { speaking = false }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                main.post { speaking = false }
            }
        })
        main.post {
            ready = true
            pending?.let(::speak)
            pending = null
        }
    }

    fun speak(text: String) {
        if (!ready) {
            pending = text
            return
        }
        speaking = true
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "story")
    }

    fun stop() {
        pending = null
        if (ready) tts.stop()
        speaking = false
    }

    fun shutdown() {
        stop()
        tts.shutdown()
    }
}

@Composable
fun rememberStorySpeaker(): StorySpeaker {
    val context = LocalContext.current
    val speaker = remember { StorySpeaker(context) }
    DisposableEffect(speaker) { onDispose { speaker.shutdown() } }
    return speaker
}
