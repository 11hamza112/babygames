package com.file.transfer.document.babygames.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Speaks short phrases aloud so pre-readers can play on their own.
 * [speak] translates English phrases into the chosen app language and uses its voice;
 * [speakEnglish] always uses an English voice (letters, NASA titles).
 */
interface Speaker {
    fun speak(text: String)
    fun speakEnglish(text: String) = speak(text)
}

object SilentSpeaker : Speaker {
    override fun speak(text: String) = Unit
}

val LocalSpeaker = staticCompositionLocalOf<Speaker> { SilentSpeaker }

/** Platform text-to-speech engine, released automatically when it leaves composition. */
interface TtsEngine {
    fun speak(text: String, languageTag: String)
}

@Composable
expect fun rememberTtsEngine(): TtsEngine

/** Tiny persistent key-value storage (SharedPreferences / NSUserDefaults). */
interface KeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
}

@Composable
expect fun rememberKeyValueStore(): KeyValueStore

/** Handles the system back gesture/button where the platform has one. */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)
