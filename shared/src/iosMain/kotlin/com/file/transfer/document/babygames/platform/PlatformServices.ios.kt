package com.file.transfer.document.babygames.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechUtterance
import platform.Foundation.NSUserDefaults

private class IosTts : TtsEngine {
    private val synthesizer = AVSpeechSynthesizer()

    override fun speak(text: String, languageTag: String) {
        synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
        val utterance = AVSpeechUtterance(string = text)
        utterance.rate = 0.42f
        utterance.pitchMultiplier = 1.15f
        utterance.voice = AVSpeechSynthesisVoice.voiceWithLanguage(languageTag)
            ?: AVSpeechSynthesisVoice.voiceWithLanguage(languageTag.substringBefore('-'))
            ?: AVSpeechSynthesisVoice.voiceWithLanguage("en-US")
        synthesizer.speakUtterance(utterance)
    }
}

@Composable
actual fun rememberTtsEngine(): TtsEngine = remember { IosTts() }

@Composable
actual fun rememberKeyValueStore(): KeyValueStore = remember {
    object : KeyValueStore {
        private val defaults = NSUserDefaults.standardUserDefaults
        override fun getString(key: String): String? = defaults.stringForKey(key)
        override fun putString(key: String, value: String) = defaults.setObject(value, forKey = key)
    }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // iOS has no system back button; the in-app back button handles navigation.
}
