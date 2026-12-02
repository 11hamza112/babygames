package com.file.transfer.document.babygames

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import com.file.transfer.document.babygames.model.GameCategory
import com.file.transfer.document.babygames.platform.LocalSpeaker
import com.file.transfer.document.babygames.platform.PlatformBackHandler
import com.file.transfer.document.babygames.platform.Speaker
import com.file.transfer.document.babygames.platform.rememberPlatformSpeaker
import com.file.transfer.document.babygames.ui.game.GameScreen
import com.file.transfer.document.babygames.ui.home.HomeScreen
import com.file.transfer.document.babygames.ui.theme.BabyTheme

@Composable
@Preview
fun App() {
    BabyTheme {
        val platformSpeaker = rememberPlatformSpeaker()
        var soundOn by rememberSaveable { mutableStateOf(true) }
        val soundOnState = rememberUpdatedState(soundOn)
        val speaker = remember(platformSpeaker) {
            Speaker { text -> if (soundOnState.value) platformSpeaker.speak(text) }
        }

        // Stars earned per game (one per completed round) for this session.
        val stars = remember { mutableStateMapOf<GameCategory, Int>() }
        var currentGameName by rememberSaveable { mutableStateOf<String?>(null) }
        val currentGame = currentGameName?.let { name -> GameCategory.entries.firstOrNull { it.name == name } }

        PlatformBackHandler(enabled = currentGame != null) { currentGameName = null }

        CompositionLocalProvider(LocalSpeaker provides speaker) {
            AnimatedContent(
                targetState = currentGame,
                transitionSpec = {
                    if (targetState != null) {
                        (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
                    } else {
                        (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { it } + fadeOut())
                    }
                },
                label = "screen",
            ) { game ->
                if (game == null) {
                    HomeScreen(
                        stars = stars,
                        soundOn = soundOn,
                        onToggleSound = {
                            soundOn = !soundOn
                            if (soundOn) platformSpeaker.speak("Sound on")
                        },
                        onOpenGame = { category ->
                            speaker.speak(category.title)
                            currentGameName = category.name
                        },
                    )
                } else {
                    GameScreen(
                        category = game,
                        onBack = { currentGameName = null },
                        onRoundComplete = { stars[game] = (stars[game] ?: 0) + 1 },
                    )
                }
            }
        }
    }
}
