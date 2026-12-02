package com.file.transfer.document.babygames.platform

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

private class AndroidTts(context: Context) : TtsEngine, TextToSpeech.OnInitListener {
    @Volatile
    private var ready = false
    private var currentTag: String? = null
    private var pending: Pair<String, String>? = null
    private val tts = TextToSpeech(context.applicationContext, this)

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        tts.setSpeechRate(0.85f)
        tts.setPitch(1.15f)
        ready = true
        pending?.let { (text, tag) -> speak(text, tag) }
        pending = null
    }

    override fun speak(text: String, languageTag: String) {
        if (!ready) {
            pending = text to languageTag
            return
        }
        if (languageTag != currentTag) {
            val result = tts.setLanguage(Locale.forLanguageTag(languageTag))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                // No voice for this language on the device: fall back to English.
                tts.setLanguage(Locale.US)
            }
            currentTag = languageTag
        }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "baby-games")
    }

    fun shutdown() {
        tts.stop()
        tts.shutdown()
    }
}

@Composable
actual fun rememberTtsEngine(): TtsEngine {
    val context = LocalContext.current
    val engine = remember { AndroidTts(context) }
    DisposableEffect(engine) {
        onDispose { engine.shutdown() }
    }
    return engine
}

@Composable
actual fun rememberKeyValueStore(): KeyValueStore {
    val context = LocalContext.current
    return remember {
        val prefs = context.applicationContext.getSharedPreferences("baby_games", Context.MODE_PRIVATE)
        object : KeyValueStore {
            override fun getString(key: String): String? = prefs.getString(key, null)
            override fun putString(key: String, value: String) {
                prefs.edit().putString(key, value).apply()
            }
        }
    }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}
