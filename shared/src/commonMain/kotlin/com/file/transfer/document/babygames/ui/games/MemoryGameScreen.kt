package com.file.transfer.document.babygames.ui.games

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.file.transfer.document.babygames.model.LevelPlan
import com.file.transfer.document.babygames.platform.LocalSpeaker
import com.file.transfer.document.babygames.i18n.LocalLanguage
import com.file.transfer.document.babygames.i18n.tr
import com.file.transfer.document.babygames.i18n.trf
import com.file.transfer.document.babygames.ui.components.ActivityTopBar
import com.file.transfer.document.babygames.ui.components.EmojiText
import com.file.transfer.document.babygames.ui.components.FloatingBubbles
import com.file.transfer.document.babygames.ui.components.WinOverlay
import com.file.transfer.document.babygames.ui.components.asTextSize
import com.file.transfer.document.babygames.ui.theme.BabyColors
import com.file.transfer.document.babygames.ui.theme.darken
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val memoryAccent = Color(0xFF9B5DE5)

private val memoryFaces = listOf(
    "Lion" to "🦁", "Panda" to "🐼", "Frog" to "🐸", "Unicorn" to "🦄", "Octopus" to "🐙", "Owl" to "🦉",
    "Dog" to "🐶", "Cat" to "🐱", "Strawberry" to "🍓", "Watermelon" to "🍉", "Rocket" to "🚀",
    "Rainbow" to "🌈", "Sun" to "🌞", "Car" to "🚗", "Balloon" to "🎈", "Ice cream" to "🍦",
    "Turtle" to "🐢", "Butterfly" to "🦋", "Dinosaur" to "🦕", "Whale" to "🐳",
)

private data class MemoryCard(val index: Int, val name: String, val emoji: String)

// Faces follow a fixed shuffled order and each level continues where the previous one stopped,
// so neighbouring levels never show the same pictures.
private val faceOrder = LevelPlan.order(memoryFaces.size, natural = false, seed = 4242)

private fun newDeck(level: Int, pairs: Int, maxPairs: Int): List<MemoryCard> {
    val start = LevelPlan.offset(level) { LevelPlan.memoryPairs(it).coerceAtMost(maxPairs) }
    return List(pairs) { memoryFaces[faceOrder[(start + it) % memoryFaces.size]] }
        .flatMap { listOf(it, it) }
        .shuffled()
        .mapIndexed { i, (name, emoji) -> MemoryCard(i, name, emoji) }
}

/** Classic flip-two-cards memory game; pairs scale with screen size. */
@Composable
fun MemoryGameScreen(level: Int, onBack: () -> Unit, onWin: () -> Unit, onNextLevel: (() -> Unit)?) {
    val speaker = LocalSpeaker.current
    val language = LocalLanguage.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(memoryAccent.copy(alpha = 0.25f).compositeOver(Color.White), BabyColors.Cream))),
    ) {
        val maxPairs = if (min(maxWidth, maxHeight) >= 600.dp) 8 else 6
        val pairs = LevelPlan.memoryPairs(level).coerceAtMost(maxPairs)
        val compact = maxWidth < 600.dp || maxHeight < 480.dp
        var serial by remember { mutableIntStateOf(0) }
        val deck = remember(level, pairs, serial) { newDeck(level, pairs, maxPairs) }
        val faceUp = remember(deck) { mutableStateListOf<Int>() }
        val matched = remember(deck) { mutableStateListOf<String>() }
        var moves by remember(deck) { mutableIntStateOf(0) }
        var busy by remember(deck) { mutableStateOf(false) }
        var won by remember(deck) { mutableStateOf(false) }

        LaunchedEffect(deck) {
            delay(400)
            speaker.speak("Find the matching pairs!")
        }

        fun flip(card: MemoryCard) {
            if (busy || won || card.index in faceUp || card.name in matched) return
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            speaker.speak(card.name)
            faceUp.add(card.index)
            if (faceUp.size < 2) return
            moves++
            val (a, b) = faceUp.map { deck[it] }
            if (a.name == b.name) {
                matched.add(a.name)
                faceUp.clear()
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                if (matched.size == pairs) {
                    scope.launch {
                        delay(700)
                        won = true
                        speaker.speak(trf("Level %1 complete!", language, level.toString()))
                        onWin()
                    }
                } else {
                    speaker.speak(trf("Yay! Two %1!", language, tr(a.name, language)))
                }
            } else {
                busy = true
                scope.launch {
                    delay(950)
                    faceUp.clear()
                    busy = false
                }
            }
        }

        FloatingBubbles(Modifier.fillMaxSize(), count = 8)

        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            ActivityTopBar(
                title = "🃏 " + trf("Level %1", level.toString()),
                color = memoryAccent,
                compact = compact,
                onBack = onBack,
                badge = "✨ ${matched.size}/$pairs",
            )
            key(deck) {
                CardGrid(
                    deck = deck,
                    isUp = { it.index in faceUp || it.name in matched },
                    isMatched = { it.name in matched },
                    onFlip = ::flip,
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp),
                )
            }
        }

        WinOverlay(
            visible = won,
            title = tr("Great memory!"),
            subtitle = trf("You found all %1 pairs in %2 tries", pairs.toString(), moves.toString()),
            accent = memoryAccent,
            onReplay = { serial++ },
            onHome = onBack,
            onNext = onNextLevel,
            homeLabel = "Levels",
        )
    }
}

@Composable
private fun CardGrid(
    deck: List<MemoryCard>,
    isUp: (MemoryCard) -> Boolean,
    isMatched: (MemoryCard) -> Boolean,
    onFlip: (MemoryCard) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val gap = 10.dp
        // Pick the column count that gives the biggest square cards.
        val (cols, cell) = (2..deck.size).map { c ->
            val rows = (deck.size + c - 1) / c
            val byWidth = (maxWidth - gap * (c - 1)) / c
            val byHeight = (maxHeight - gap * (rows - 1)) / rows
            c to min(byWidth, byHeight)
        }.maxBy { it.second.value }
        val cardSize = min(cell, 170.dp)
        Column(verticalArrangement = Arrangement.spacedBy(gap), horizontalAlignment = Alignment.CenterHorizontally) {
            deck.chunked(cols).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { card ->
                        FlipCard(card, isUp(card), isMatched(card), cardSize) { onFlip(card) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlipCard(card: MemoryCard, up: Boolean, matched: Boolean, dim: Dp, onClick: () -> Unit) {
    val rotation by animateFloatAsState(if (up) 180f else 0f, tween(380), label = "flip")
    val pulse by animateFloatAsState(if (matched) 1.06f else 1f, spring(dampingRatio = 0.3f, stiffness = 300f), label = "pulse")
    val shape = RoundedCornerShape(dim * 0.18f)
    Box(
        Modifier
            .size(dim)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
                scaleX = pulse
                scaleY = pulse
            }
            .shadow(6.dp, shape)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (rotation <= 90f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(memoryAccent, BabyColors.Bubblegum)), shape)
                    .border(4.dp, Color.White.copy(alpha = 0.6f), shape),
                contentAlignment = Alignment.Center,
            ) {
                Text("?", color = Color.White, fontSize = (dim * 0.5f).asTextSize(), fontWeight = FontWeight.Black)
            }
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f }
                    .background(Color.White, shape)
                    .border(4.dp, if (matched) BabyColors.Leaf else BabyColors.Sky.darken(0.1f), shape),
                contentAlignment = Alignment.Center,
            ) {
                EmojiText(card.emoji, dim * 0.62f)
            }
        }
    }
}
