package com.file.transfer.document.babygames.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/** Speaks short phrases aloud (item names, praise) so pre-readers can play on their own. */
fun interface Speaker {
    fun speak(text: String)
}

object SilentSpeaker : Speaker {
    override fun speak(text: String) = Unit
}

val LocalSpeaker = staticCompositionLocalOf<Speaker> { SilentSpeaker }

/** Platform text-to-speech engine, released automatically when it leaves composition. */
@Composable
expect fun rememberPlatformSpeaker(): Speaker

/** Handles the system back gesture/button where the platform has one. */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)
