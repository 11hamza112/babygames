package com.file.transfer.document.babygames.ui.levels

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.file.transfer.document.babygames.i18n.LocalLanguage
import com.file.transfer.document.babygames.i18n.tr
import com.file.transfer.document.babygames.i18n.trf
import com.file.transfer.document.babygames.model.LEVEL_COUNT
import com.file.transfer.document.babygames.platform.LocalSpeaker
import com.file.transfer.document.babygames.ui.components.ActivityTopBar
import com.file.transfer.document.babygames.ui.components.FloatingBubbles
import com.file.transfer.document.babygames.ui.components.asTextSize
import com.file.transfer.document.babygames.ui.theme.BabyColors

/**
 * Level map for one game. Level 1 is always open; every finished level opens the next one.
 * [completed] is how many levels the child has finished so far.
 */
@Composable
fun LevelsScreen(
    title: String,
    emoji: String,
    startColor: Color,
    endColor: Color,
    completed: Int,
    onBack: () -> Unit,
    onPlay: (Int) -> Unit,
) {
    val speaker = LocalSpeaker.current
    val language = LocalLanguage.current
    val haptics = LocalHapticFeedback.current
    val current = (completed + 1).coerceAtMost(LEVEL_COUNT)

    LaunchedEffect(Unit) { speaker.speak("Choose a level") }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(startColor.copy(alpha = 0.3f).compositeOver(Color.White), BabyColors.Cream))),
    ) {
        val compact = maxWidth < 600.dp || maxHeight < 480.dp
        FloatingBubbles(Modifier.fillMaxSize(), count = 8)
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            ActivityTopBar(
                title = "$emoji ${tr(title)}",
                color = startColor,
                compact = compact,
                onBack = onBack,
                badge = "⭐ ${completed.coerceAtMost(LEVEL_COUNT)}/$LEVEL_COUNT",
            )
            Text(
                text = tr("Choose a level"),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                color = BabyColors.Ink,
                fontSize = if (compact) 18.sp else 24.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth().padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                val gap = 14.dp
                // Choose the column count (2, 4 or 8) that gives the biggest tiles.
                val (cols, cell) = listOf(2, 4, 8).map { c ->
                    val rows = (LEVEL_COUNT + c - 1) / c
                    c to min((maxWidth - gap * (c - 1)) / c, (maxHeight - gap * (rows - 1)) / rows)
                }.maxBy { it.second.value }
                val tile = min(cell, 150.dp)
                Column(verticalArrangement = Arrangement.spacedBy(gap), horizontalAlignment = Alignment.CenterHorizontally) {
                    (1..LEVEL_COUNT).chunked(cols).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            row.forEach { level ->
                                LevelTile(
                                    level = level,
                                    state = when {
                                        level <= completed -> TileState.Done
                                        level == current -> TileState.Current
                                        else -> TileState.Locked
                                    },
                                    startColor = startColor,
                                    endColor = endColor,
                                    dim = tile,
                                    onClick = {
                                        if (level <= current) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            speaker.speak(trf("Level %1", language, level.toString()))
                                            onPlay(level)
                                        } else {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            speaker.speak(trf("Finish level %1 first!", language, current.toString()))
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class TileState { Done, Current, Locked }

@Composable
private fun LevelTile(
    level: Int,
    state: TileState,
    startColor: Color,
    endColor: Color,
    dim: Dp,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (pressed) 0.9f else 1f, spring(dampingRatio = 0.5f), label = "press")
    // The next level to play gently bounces so little ones know where to tap.
    val bounce by rememberInfiniteTransition(label = "levelBounce").animateFloat(
        initialValue = 0f,
        targetValue = if (state == TileState.Current) 1f else 0f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "levelBounceValue",
    )
    // Locked tiles shake when tapped.
    val shake = remember { Animatable(0f) }
    var taps by remember { mutableIntStateOf(0) }
    LaunchedEffect(taps) {
        if (taps > 0) for (x in listOf(-10f, 9f, -7f, 5f, -2f, 0f)) shake.animateTo(x, tween(50))
    }

    val shape = RoundedCornerShape(dim * 0.26f)
    val background = when (state) {
        TileState.Locked -> Brush.linearGradient(listOf(Color(0xFFD9D6E6), Color(0xFFC4C0D6)))
        else -> Brush.linearGradient(listOf(startColor, endColor))
    }
    Box(
        Modifier
            .size(dim)
            .graphicsLayer {
                val s = pressScale * (1f + bounce * 0.06f)
                scaleX = s
                scaleY = s
                translationY = -bounce * 6.dp.toPx()
                translationX = shake.value.dp.toPx()
            }
            .shadow(if (state == TileState.Current) 12.dp else 5.dp, shape)
            .background(background, shape)
            .border(if (state == TileState.Current) 4.dp else 0.dp, Color.White, shape)
            .clickable(interaction, indication = null) {
                if (state == TileState.Locked) taps++
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = level.toString(),
            color = if (state == TileState.Locked) Color.White.copy(alpha = 0.8f) else Color.White,
            fontSize = (dim * 0.46f).asTextSize(),
            fontWeight = FontWeight.Black,
        )
        val badge = dim * 0.3f
        when (state) {
            TileState.Done -> Badge("⭐", badge, Color.White, Modifier.align(Alignment.TopEnd))
            TileState.Locked -> Badge("🔒", badge, Color.White.copy(alpha = 0.9f), Modifier.align(Alignment.BottomEnd))
            TileState.Current -> Badge("▶", badge, BabyColors.Leaf, Modifier.align(Alignment.BottomEnd), textColor = Color.White)
        }
    }
}

@Composable
private fun Badge(text: String, dim: Dp, color: Color, modifier: Modifier, textColor: Color = BabyColors.Ink) {
    Box(
        modifier
            .padding(dim * 0.12f)
            .size(dim)
            .background(color, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = textColor, fontSize = (dim * 0.5f).asTextSize(), fontWeight = FontWeight.Black)
    }
}

