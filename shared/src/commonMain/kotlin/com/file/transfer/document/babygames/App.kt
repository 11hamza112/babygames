package com.file.transfer.document.babygames

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.file.transfer.document.babygames.model.GameCategory
import com.file.transfer.document.babygames.platform.LocalSpeaker
import com.file.transfer.document.babygames.platform.PlatformBackHandler
import com.file.transfer.document.babygames.platform.Speaker
import com.file.transfer.document.babygames.platform.rememberPlatformSpeaker
import com.file.transfer.document.babygames.ui.components.BabyBottomBar
import com.file.transfer.document.babygames.ui.components.MainTab
import com.file.transfer.document.babygames.ui.draw.DrawScreen
import com.file.transfer.document.babygames.ui.game.GameScreen
import com.file.transfer.document.babygames.ui.games.BalloonPopScreen
import com.file.transfer.document.babygames.ui.games.MemoryGameScreen
import com.file.transfer.document.babygames.ui.home.HomeScreen
import com.file.transfer.document.babygames.ui.home.MiniGame
import com.file.transfer.document.babygames.ui.home.dragGameId
import com.file.transfer.document.babygames.ui.reels.ReelsScreen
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

        // Stars earned per game id (one per completed round / win) for this session.
        val stars = remember { mutableStateMapOf<String, Int>() }
        var tabName by rememberSaveable { mutableStateOf(MainTab.Games.name) }
        val tab = MainTab.valueOf(tabName)
        // The open game, e.g. "drag:Colors", "memory" or "balloons"; null shows the tabs.
        var activity by rememberSaveable { mutableStateOf<String?>(null) }

        fun award(id: String) {
            stars[id] = (stars[id] ?: 0) + 1
        }

        PlatformBackHandler(enabled = activity != null || tab != MainTab.Games) {
            if (activity != null) activity = null else tabName = MainTab.Games.name
        }

        CompositionLocalProvider(LocalSpeaker provides speaker) {
            AnimatedContent(
                targetState = activity,
                transitionSpec = {
                    if (targetState != null) {
                        (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
                    } else {
                        (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { it } + fadeOut())
                    }
                },
                label = "screen",
            ) { open ->
                val close = { activity = null }
                when {
                    open == null -> MainTabs(
                        tab = tab,
                        onTab = {
                            if (it != tab) {
                                tabName = it.name
                                speaker.speak(it.label)
                            }
                        },
                        stars = stars,
                        soundOn = soundOn,
                        onToggleSound = {
                            soundOn = !soundOn
                            if (soundOn) platformSpeaker.speak("Sound on")
                        },
                        onOpen = { id ->
                            activity = id
                        },
                    )

                    open == MiniGame.Memory.id -> MemoryGameScreen(onBack = close, onWin = { award(open) })
                    open == MiniGame.Balloons.id -> BalloonPopScreen(onBack = close, onWin = { award(open) })

                    else -> {
                        val category = GameCategory.entries.firstOrNull { dragGameId(it) == open }
                        if (category == null) {
                            LaunchedEffect(open) { activity = null }
                        } else {
                            GameScreen(
                                category = category,
                                onBack = close,
                                onRoundComplete = { award(open) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MainTabs(
    tab: MainTab,
    onTab: (MainTab) -> Unit,
    stars: Map<String, Int>,
    soundOn: Boolean,
    onToggleSound: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val speaker = LocalSpeaker.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val short = maxHeight < 480.dp
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Crossfade(targetState = tab, label = "tab") { current ->
                    when (current) {
                        MainTab.Games -> HomeScreen(
                            stars = stars,
                            soundOn = soundOn,
                            onToggleSound = onToggleSound,
                            onOpen = { id ->
                                val title = MiniGame.entries.firstOrNull { it.id == id }?.title
                                    ?: GameCategory.entries.firstOrNull { dragGameId(it) == id }?.title
                                title?.let(speaker::speak)
                                onOpen(id)
                            },
                        )

                        MainTab.Cartoons -> ReelsScreen()
                        MainTab.Draw -> DrawScreen()
                    }
                }
            }
            BabyBottomBar(selected = tab, onSelect = onTab, short = short)
        }
    }
}
