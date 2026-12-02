package com.file.transfer.document.babygames.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import com.file.transfer.document.babygames.ui.theme.BabyColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Seconds since first composition, updated every frame. Read it only inside draw lambdas. */
@Composable
fun rememberAnimationTime(): State<Float> {
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { time.floatValue = (it - start) / 1_000_000_000f }
        }
    }
    return time
}

private class Bubble(val x: Float, val phase: Float, val radiusDp: Float, val speed: Float, val color: Color)

/** Soft bubbles drifting upwards; used as a calm, playful background. */
@Composable
fun FloatingBubbles(modifier: Modifier = Modifier, count: Int = 14) {
    val bubbles = remember {
        List(count) {
            Bubble(
                x = Random.nextFloat(),
                phase = Random.nextFloat(),
                radiusDp = 14f + Random.nextFloat() * 34f,
                speed = 0.02f + Random.nextFloat() * 0.035f,
                color = BabyColors.playful.random(),
            )
        }
    }
    val time = rememberAnimationTime()
    Canvas(modifier) {
        val t = time.value
        bubbles.forEach { b ->
            val progress = (t * b.speed + b.phase) % 1f
            val r = b.radiusDp * density
            val y = size.height * 1.1f - progress * size.height * 1.25f
            val x = b.x * size.width + sin(t * 0.8f + b.phase * 10f) * 12f * density
            drawCircle(b.color.copy(alpha = 0.18f), r, Offset(x, y))
            drawCircle(Color.White.copy(alpha = 0.4f), r * 0.25f, Offset(x - r * 0.35f, y - r * 0.35f))
        }
    }
}

private class ConfettiPiece(
    val x: Float,
    val phase: Float,
    val speed: Float,
    val sizeDp: Float,
    val color: Color,
    val spin: Float,
    val sway: Float,
)

/** Endless falling confetti for celebrations. */
@Composable
fun Confetti(modifier: Modifier = Modifier, count: Int = 70) {
    val pieces = remember {
        List(count) {
            ConfettiPiece(
                x = Random.nextFloat(),
                phase = Random.nextFloat(),
                speed = 0.18f + Random.nextFloat() * 0.22f,
                sizeDp = 7f + Random.nextFloat() * 8f,
                color = BabyColors.playful.random(),
                spin = 180f + Random.nextFloat() * 540f,
                sway = 8f + Random.nextFloat() * 18f,
            )
        }
    }
    val time = rememberAnimationTime()
    Canvas(modifier) {
        val t = time.value
        pieces.forEach { p ->
            val progress = (t * p.speed + p.phase) % 1f
            val s = p.sizeDp * density
            val y = progress * (size.height + 4 * s) - 2 * s
            val x = p.x * size.width + sin(progress * 4f * PI.toFloat() + p.phase * 6f) * p.sway * density
            rotate(degrees = progress * p.spin, pivot = Offset(x, y)) {
                drawRect(p.color, topLeft = Offset(x - s / 2f, y - s / 4f), size = Size(s, s / 2f))
            }
        }
    }
}

/** A one-shot ring of sparkles that bursts outwards from the centre. */
@Composable
fun SparkleBurst(modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(durationMillis = 800, easing = FastOutSlowInEasing)) }
    Canvas(modifier) {
        val p = progress.value
        if (p >= 1f) return@Canvas
        val maxR = size.minDimension * 0.75f
        val dot = size.minDimension * 0.05f
        for (i in 0 until 12) {
            val a = i * 2 * PI / 12
            val r = maxR * p
            val c = center + Offset((cos(a) * r).toFloat(), (sin(a) * r).toFloat())
            drawCircle(
                BabyColors.playful[i % BabyColors.playful.size].copy(alpha = 1f - p),
                radius = dot * (1f - p * 0.5f),
                center = c,
            )
        }
    }
}

/** An emoji that gently bobs up and down. */
@Composable
fun BouncingEmoji(emoji: String, dim: Dp, modifier: Modifier = Modifier, periodMillis: Int = 900) {
    val bounce = rememberInfiniteTransition(label = "bounce").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(periodMillis, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bounceValue",
    )
    EmojiText(
        emoji = emoji,
        box = dim,
        modifier = modifier.graphicsLayer {
            translationY = -bounce.value * dim.toPx() * 0.12f
            rotationZ = (bounce.value - 0.5f) * 8f
        },
    )
}
