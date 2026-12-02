package com.file.transfer.document.babygames.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import com.file.transfer.document.babygames.platform.LocalSpeaker
import com.file.transfer.document.babygames.i18n.LocalLanguage
import com.file.transfer.document.babygames.i18n.tr
import com.file.transfer.document.babygames.i18n.trf
import com.file.transfer.document.babygames.ui.components.ActivityTopBar
import com.file.transfer.document.babygames.ui.components.RoundIconButton
import com.file.transfer.document.babygames.ui.components.WinOverlay
import com.file.transfer.document.babygames.ui.components.asTextSize
import com.file.transfer.document.babygames.ui.theme.BabyColors
import com.file.transfer.document.babygames.ui.theme.darken
import com.file.transfer.document.babygames.ui.theme.lighten
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val POP_GOAL = 10
private const val POP_ANIM_MS = 380L

private data class PopOption(val label: String, val speech: String, val color: Color?)

enum class PopMode(val title: String, val emoji: String) {
    Letters("ABC", "🔤"),
    Numbers("123", "🔢"),
    Colors("Colors", "🎨"),
}

private val popColors = listOf(
    PopOption("", "Red", Color(0xFFFF3B3B)),
    PopOption("", "Orange", Color(0xFFFF9500)),
    PopOption("", "Yellow", Color(0xFFFFD60A)),
    PopOption("", "Green", Color(0xFF34C759)),
    PopOption("", "Blue", Color(0xFF1E7BFF)),
    PopOption("", "Purple", Color(0xFF9B5DE5)),
    PopOption("", "Pink", Color(0xFFFF6FB5)),
)

private fun optionsFor(mode: PopMode): List<PopOption> = when (mode) {
    // A handful of letters per game keeps the target easy to spot.
    PopMode.Letters -> ('A'..'Z').shuffled().take(5).map { PopOption("$it", "the letter %1", null) }
    PopMode.Numbers -> (1..9).shuffled().take(5).map { PopOption("$it", "number %1", null) }
    PopMode.Colors -> popColors.shuffled().take(5)
}

private data class Balloon(
    val id: Long,
    val option: PopOption,
    val color: Color,
    val x: Float,
    val born: Long,
    val duration: Long,
    val swayPhase: Float,
)

private val balloonAccent = Color(0xFFFF6B6B)

/** Balloons float up; the child pops the one the voice asks for. */
@Composable
fun BalloonPopScreen(onBack: () -> Unit, onWin: () -> Unit) {
    val speaker = LocalSpeaker.current
    val language = LocalLanguage.current
    val haptics = LocalHapticFeedback.current
    var modeName by rememberSaveable { mutableStateOf(PopMode.Letters.name) }
    val mode = PopMode.valueOf(modeName)
    var serial by remember { mutableIntStateOf(0) }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF8FD3FF), Color(0xFFCDEBFF), BabyColors.Cream))),
    ) {
        val compact = maxWidth < 600.dp || maxHeight < 480.dp
        val areaW = maxWidth
        val areaH = maxHeight
        key(mode, serial) {
            val options = remember { optionsFor(mode) }
            var target by remember { mutableStateOf(options.random()) }
            var score by remember { mutableIntStateOf(0) }
            var won by remember { mutableStateOf(false) }
            val balloons = remember { mutableStateListOf<Balloon>() }
            val popped = remember { mutableStateMapOf<Long, Long>() }
            val wobbles = remember { mutableStateMapOf<Long, Long>() }
            var now by remember { mutableLongStateOf(0L) }

            fun said(o: PopOption) = if (o.label.isEmpty()) tr(o.speech, language) else trf(o.speech, language, o.label)
            fun prompt() = speaker.speak(trf("Pop %1!", language, said(target)))

            LaunchedEffect(Unit) {
                delay(400)
                prompt()
            }

            // Game clock: moves balloons, removes finished ones and spawns new ones.
            LaunchedEffect(Unit) {
                var nextId = 0L
                var lastSpawn = 0L
                while (true) {
                    withFrameMillis { t ->
                        now = t
                        balloons.removeAll { b ->
                            val poppedAt = popped[b.id]
                            (poppedAt != null && t - poppedAt > POP_ANIM_MS) || t - b.born > b.duration
                        }
                        val alive = balloons.filter { it.id !in popped }
                        val interval = if (alive.size < 3) 450L else 1000L
                        if (!won && alive.size < 7 && t - lastSpawn > interval) {
                            lastSpawn = t
                            val hasTarget = alive.any { it.option == target }
                            val option = if (!hasTarget || Random.nextFloat() < 0.25f) target else options.random()
                            // Avoid stacking on top of a balloon that was just released.
                            val recentX = alive.filter { t - it.born < 1500 }.map { it.x }
                            var x = Random.nextFloat()
                            repeat(6) { if (recentX.any { r -> kotlin.math.abs(r - x) < 0.22f }) x = Random.nextFloat() }
                            balloons.add(
                                Balloon(
                                    id = nextId++,
                                    option = option,
                                    color = option.color ?: BabyColors.playful.random(),
                                    x = x,
                                    born = t,
                                    duration = (7200L - score * 250L).coerceAtLeast(4200L),
                                    swayPhase = Random.nextFloat() * 6f,
                                ),
                            )
                        }
                    }
                }
            }

            fun tap(b: Balloon) {
                if (won || b.id in popped) return
                if (b.option == target) {
                    popped[b.id] = now
                    score++
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (score >= POP_GOAL) {
                        won = true
                        speaker.speak("Hooray! You popped them all!")
                        onWin()
                    } else {
                        val next = if (options.size > 1 && Random.nextFloat() < 0.6f) options.filter { it != target }.random() else target
                        target = next
                        speaker.speak(trf("Pop! Now pop %1!", language, said(next)))
                    }
                } else {
                    wobbles[b.id] = now
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    speaker.speak(trf("That's %1. Find %2!", language, said(b.option), said(target)))
                }
            }

            Box(Modifier.fillMaxSize().clipToBounds()) {
                val minDim = if (areaW < areaH) areaW else areaH
                val balloonW = (minDim * 0.2f).coerceIn(76.dp, 132.dp)
                balloons.forEach { b ->
                    key(b.id) {
                        BalloonView(
                            balloon = b,
                            now = now,
                            poppedAt = popped[b.id],
                            wobbleAt = wobbles[b.id],
                            width = balloonW,
                            areaWidth = areaW,
                            areaHeight = areaH,
                            onTap = { tap(b) },
                        )
                    }
                }
            }

            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                ActivityTopBar(
                    title = "🎈 " + tr("Balloon Pop"),
                    color = balloonAccent,
                    compact = compact,
                    onBack = onBack,
                    badge = "🎈 $score/$POP_GOAL",
                )
                TargetBanner(target = target, compact = compact, onSpeak = { prompt() })
                Spacer(Modifier.weight(1f))
                ModePicker(
                    selected = mode,
                    onSelect = {
                        if (it != mode) {
                            modeName = it.name
                            speaker.speak(it.title)
                        }
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 12.dp),
                )
            }

            WinOverlay(
                visible = won,
                title = tr("Pop-tastic!"),
                subtitle = trf("You popped %1 balloons!", POP_GOAL.toString()),
                accent = balloonAccent,
                onReplay = { serial++ },
                onHome = onBack,
            )
        }
    }
}

@Composable
private fun TargetBanner(target: PopOption, compact: Boolean, onSpeak: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .widthIn(max = 520.dp)
                .background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(28.dp))
                .padding(horizontal = 16.dp, vertical = if (compact) 6.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                tr("Pop"),
                color = BabyColors.Ink,
                fontSize = if (compact) 22.sp else 30.sp,
                fontWeight = FontWeight.Black,
            )
            Spacer(Modifier.width(10.dp))
            val chip = if (compact) 46.dp else 60.dp
            Box(
                Modifier
                    .size(chip)
                    .background(target.color ?: BabyColors.Coral, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (target.label.isNotEmpty()) {
                    Text(target.label, color = Color.White, fontSize = (chip * 0.55f).asTextSize(), fontWeight = FontWeight.Black)
                }
            }
            if (target.color != null) {
                Spacer(Modifier.width(10.dp))
                Text(
                    tr(target.speech),
                    color = target.color.darken(0.25f),
                    fontSize = if (compact) 22.sp else 30.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            RoundIconButton(onClick = onSpeak, dim = if (compact) 44.dp else 54.dp, background = BabyColors.Sun) {
                Text("🔊", fontSize = if (compact) 20.sp else 24.sp)
            }
        }
    }
}

@Composable
private fun ModePicker(selected: PopMode, onSelect: (PopMode) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(50))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PopMode.entries.forEach { m ->
            val on = m == selected
            Text(
                "${m.emoji} ${tr(m.title)}",
                modifier = Modifier
                    .background(if (on) balloonAccent else Color.Transparent, RoundedCornerShape(50))
                    .clickable(remember { MutableInteractionSource() }, indication = null) { onSelect(m) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                color = if (on) Color.White else BabyColors.Ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Composable
private fun BalloonView(
    balloon: Balloon,
    now: Long,
    poppedAt: Long?,
    wobbleAt: Long?,
    width: Dp,
    areaWidth: Dp,
    areaHeight: Dp,
    onTap: () -> Unit,
) {
    val density = LocalDensity.current
    val height = width * 1.25f
    val totalHeight = height * 1.55f
    val progress = ((now - balloon.born).toFloat() / balloon.duration).coerceIn(0f, 1f)
    val travel = areaHeight + totalHeight
    val y = areaHeight - travel * progress
    val sway = sin(progress * 9f + balloon.swayPhase) * 10f
    val x = (areaWidth - width) * balloon.x
    val wobble = wobbleAt?.let { w ->
        val e = (now - w).toFloat()
        if (e < 400f) sin(e / 30f) * 14f * (1f - e / 400f) else 0f
    } ?: 0f
    val offset = with(density) { IntOffset((x.toPx() + sway.dp.toPx()).roundToInt(), y.toPx().roundToInt()) }

    Box(
        Modifier
            .offset { offset }
            .size(width, totalHeight)
            .graphicsLayer { rotationZ = wobble }
            .clickable(remember { MutableInteractionSource() }, indication = null, enabled = poppedAt == null, onClick = onTap),
    ) {
        if (poppedAt != null) {
            val t = ((now - poppedAt).toFloat() / POP_ANIM_MS).coerceIn(0f, 1f)
            Canvas(Modifier.size(width, height)) {
                val c = Offset(size.width / 2, size.height / 2)
                val r = size.minDimension * (0.2f + 0.5f * t)
                repeat(10) { i ->
                    val a = (i / 10f) * 2f * PI.toFloat()
                    drawCircle(
                        balloon.color.copy(alpha = 1f - t),
                        radius = size.minDimension * 0.07f * (1f - t * 0.5f),
                        center = c + Offset(cos(a) * r, sin(a) * r),
                    )
                }
            }
            Text(
                "POP!",
                modifier = Modifier.align(Alignment.TopCenter).padding(top = height * 0.3f).graphicsLayer { alpha = 1f - t },
                color = balloon.color.darken(0.3f),
                fontSize = (width * 0.26f).asTextSize(),
                fontWeight = FontWeight.Black,
            )
        } else {
            Canvas(Modifier.size(width, totalHeight)) {
                val bw = size.width
                val bh = height.toPx()
                // String
                val string = Path().apply {
                    moveTo(bw / 2, bh)
                    cubicTo(bw * 0.35f, bh * 1.15f, bw * 0.65f, bh * 1.35f, bw / 2, size.height)
                }
                drawPath(string, BabyColors.InkSoft.copy(alpha = 0.7f), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                // Knot
                val knot = Path().apply {
                    moveTo(bw / 2, bh * 0.95f)
                    lineTo(bw / 2 - bw * 0.07f, bh * 1.04f)
                    lineTo(bw / 2 + bw * 0.07f, bh * 1.04f)
                    close()
                }
                drawPath(knot, balloon.color.darken(0.2f))
                // Body with a soft gradient and shine
                drawOval(
                    Brush.radialGradient(
                        listOf(balloon.color.lighten(0.35f), balloon.color, balloon.color.darken(0.15f)),
                        center = Offset(bw * 0.38f, bh * 0.35f),
                        radius = bw * 0.75f,
                    ),
                    size = Size(bw, bh * 0.97f),
                )
                drawOval(
                    Color.White.copy(alpha = 0.45f),
                    topLeft = Offset(bw * 0.2f, bh * 0.14f),
                    size = Size(bw * 0.16f, bh * 0.24f),
                )
            }
            if (balloon.option.label.isNotEmpty()) {
                Box(Modifier.size(width, height), contentAlignment = Alignment.Center) {
                    Text(
                        balloon.option.label,
                        color = Color.White,
                        fontSize = (width * 0.45f).asTextSize(),
                        fontWeight = FontWeight.Black,
                        style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.3f), Offset(0f, 3f), 4f)),
                    )
                }
            }
        }
    }
}
