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
import com.file.transfer.document.babygames.model.LEVEL_COUNT
import com.file.transfer.document.babygames.ui.levels.LevelsScreen
import com.file.transfer.document.babygames.model.CartoonChannel
import com.file.transfer.document.babygames.model.CartoonRepository
import com.file.transfer.document.babygames.platform.rememberVideoPreloader
import kotlinx.coroutines.launch
import com.file.transfer.document.babygames.platform.LocalSpeaker
import com.file.transfer.document.babygames.platform.PlatformBackHandler
import com.file.transfer.document.babygames.platform.Speaker
import com.file.transfer.document.babygames.platform.rememberKeyValueStore
import com.file.transfer.document.babygames.platform.rememberTtsEngine
import com.file.transfer.document.babygames.i18n.AppLanguage
import com.file.transfer.document.babygames.i18n.LocalLanguage
import com.file.transfer.document.babygames.i18n.tr
import com.file.transfer.document.babygames.ui.start.LanguageScreen
import com.file.transfer.document.babygames.ui.start.SplashScreen
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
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

private const val KEY_LANGUAGE = "language"
private const val KEY_SOUND = "sound"

private fun progressKey(gameId: String) = "done:$gameId"

/** What the main area shows: the tabs, a game's level map, or a level being played. */
private data class Screen(val game: String?, val level: Int?) {
    val depth get() = when {
        game == null -> 0
        level == null -> 1
        else -> 2
    }
}

@Composable
@Preview
fun App() {
    BabyTheme {
        val tts = rememberTtsEngine()
        val store = rememberKeyValueStore()
        var soundOn by rememberSaveable { mutableStateOf(store.getString(KEY_SOUND) != "off") }
        var languageCode by rememberSaveable { mutableStateOf(store.getString(KEY_LANGUAGE)) }
        val language = AppLanguage.fromCode(languageCode) ?: AppLanguage.English
        val soundOnState = rememberUpdatedState(soundOn)
        val languageState = rememberUpdatedState(language)
        val speaker = remember(tts) {
            object : Speaker {
                override fun speak(text: String) {
                    val lang = languageState.value
                    if (soundOnState.value) tts.speak(tr(text, lang), lang.ttsTag)
                }

                override fun speakEnglish(text: String) {
                    if (soundOnState.value) tts.speak(text, AppLanguage.English.ttsTag)
                }
            }
        }

        // Warm the cartoon feed while the splash plays: first page of every channel plus
        // the first two videos of each, so the Cartoons tab opens instantly.
        val preloader = rememberVideoPreloader()
        LaunchedEffect(Unit) {
            CartoonChannel.entries.forEach { channel ->
                launch {
                    runCatching { CartoonRepository.page(channel, 1) }.getOrNull()
                        ?.reels?.take(2)?.forEach { preloader.preload(it.videoUrl) }
                }
            }
        }

        // Splash on every cold start, then the language picker the very first time.
        var splashDone by rememberSaveable { mutableStateOf(false) }
        var choosingLanguage by rememberSaveable { mutableStateOf(false) }
        val firstRun = languageCode == null

        // Levels finished per game id, saved on the device so children continue where they were.
        val allGameIds = remember { MiniGame.entries.map { it.id } + GameCategory.entries.map(::dragGameId) }
        val progress = remember {
            mutableStateMapOf<String, Int>().apply {
                allGameIds.forEach { id -> store.getString(progressKey(id))?.toIntOrNull()?.let { put(id, it) } }
            }
        }
        var tabName by rememberSaveable { mutableStateOf(MainTab.Games.name) }
        val tab = MainTab.valueOf(tabName)
        // The open game, e.g. "drag:Colors", "memory" or "balloons"; null shows the tabs.
        var activity by rememberSaveable { mutableStateOf<String?>(null) }
        // The level being played inside [activity]; null shows that game's level map.
        var playingLevel by rememberSaveable { mutableStateOf<Int?>(null) }

        fun completeLevel(id: String, level: Int) {
            if (level > (progress[id] ?: 0)) {
                progress[id] = level
                store.putString(progressKey(id), level.toString())
            }
        }

        PlatformBackHandler(enabled = splashDone && !firstRun && (choosingLanguage || activity != null || tab != MainTab.Games)) {
            when {
                choosingLanguage -> choosingLanguage = false
                playingLevel != null -> playingLevel = null
                activity != null -> activity = null
                else -> tabName = MainTab.Games.name
            }
        }

        CompositionLocalProvider(
            LocalSpeaker provides speaker,
            LocalLanguage provides language,
            LocalLayoutDirection provides if (language.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {
            if (!splashDone) {
                SplashScreen(onFinished = { splashDone = true })
            } else if (firstRun || choosingLanguage) {
                // First run previews English until the child picks something.
                var preview by remember { mutableStateOf(language) }
                CompositionLocalProvider(
                    LocalLanguage provides preview,
                    LocalLayoutDirection provides if (preview.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    LanguageScreen(
                        selected = preview,
                        firstRun = firstRun,
                        onPick = {
                            preview = it
                            if (soundOn) tts.speak(it.hello, it.ttsTag)
                        },
                        onConfirm = {
                            store.putString(KEY_LANGUAGE, preview.code)
                            languageCode = preview.code
                            choosingLanguage = false
                        },
                        onBack = { choosingLanguage = false },
                    )
                }
            } else AnimatedContent(
                targetState = Screen(activity, playingLevel),
                transitionSpec = {
                    if (targetState.depth >= initialState.depth) {
                        (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
                    } else {
                        (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { it } + fadeOut())
                    }
                },
                label = "screen",
            ) { screen ->
                val open = screen.game
                val level = screen.level
                when {
                    open == null -> MainTabs(
                        tab = tab,
                        onTab = {
                            if (it != tab) {
                                tabName = it.name
                                speaker.speak(it.label)
                            }
                        },
                        stars = progress,
                        soundOn = soundOn,
                        onToggleSound = {
                            soundOn = !soundOn
                            store.putString(KEY_SOUND, if (soundOn) "on" else "off")
                            if (soundOn) tts.speak(tr("Sound on", language), language.ttsTag)
                        },
                        onOpen = { id ->
                            playingLevel = null
                            activity = id
                        },
                        onLanguage = { choosingLanguage = true },
                    )

                    level == null -> {
                        val mini = MiniGame.entries.firstOrNull { it.id == open }
                        val category = GameCategory.entries.firstOrNull { dragGameId(it) == open }
                        if (mini == null && category == null) {
                            LaunchedEffect(open) { activity = null }
                        } else {
                            LevelsScreen(
                                title = mini?.title ?: category!!.title,
                                emoji = mini?.emoji ?: category!!.emoji,
                                startColor = mini?.startColor ?: category!!.startColor,
                                endColor = mini?.endColor ?: category!!.endColor,
                                completed = progress[open] ?: 0,
                                onBack = { activity = null },
                                onPlay = { playingLevel = it },
                            )
                        }
                    }

                    else -> {
                        val back = { playingLevel = null }
                        val complete = { completeLevel(open, level) }
                        val next: (() -> Unit)? = if (level < LEVEL_COUNT) ({ playingLevel = level + 1 }) else null
                        val category = GameCategory.entries.firstOrNull { dragGameId(it) == open }
                        when {
                            open == MiniGame.Memory.id ->
                                MemoryGameScreen(level = level, onBack = back, onWin = complete, onNextLevel = next)

                            open == MiniGame.Balloons.id ->
                                BalloonPopScreen(level = level, onBack = back, onWin = complete, onNextLevel = next)

                            category != null -> GameScreen(
                                category = category,
                                level = level,
                                onBack = back,
                                onLevelComplete = complete,
                                onNextLevel = next,
                            )

                            else -> LaunchedEffect(open) { activity = null }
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
    onLanguage: () -> Unit,
) {
    val speaker = LocalSpeaker.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val short = maxHeight < 480.dp
        var reelsFullscreen by remember { mutableStateOf(false) }
        LaunchedEffect(tab) { if (tab != MainTab.Cartoons) reelsFullscreen = false }
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Crossfade(targetState = tab, label = "tab") { current ->
                    when (current) {
                        MainTab.Games -> HomeScreen(
                            stars = stars,
                            soundOn = soundOn,
                            onToggleSound = onToggleSound,
                            onLanguage = onLanguage,
                            onOpen = { id ->
                                val title = MiniGame.entries.firstOrNull { it.id == id }?.title
                                    ?: GameCategory.entries.firstOrNull { dragGameId(it) == id }?.title
                                title?.let(speaker::speak)
                                onOpen(id)
                            },
                        )

                        MainTab.Cartoons -> ReelsScreen(
                            fullscreen = reelsFullscreen,
                            onFullscreenChange = { reelsFullscreen = it },
                        )
                        MainTab.Draw -> DrawScreen()
                    }
                }
            }
            if (!reelsFullscreen) BabyBottomBar(selected = tab, onSelect = onTab, short = short)
        }
    }
}
