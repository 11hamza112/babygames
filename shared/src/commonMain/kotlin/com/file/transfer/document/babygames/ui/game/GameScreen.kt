package com.file.transfer.document.babygames.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.file.transfer.document.babygames.model.GameCategory
import com.file.transfer.document.babygames.model.MatchPair
import com.file.transfer.document.babygames.model.Round
import com.file.transfer.document.babygames.model.RoundGenerator
import com.file.transfer.document.babygames.model.Visual
import com.file.transfer.document.babygames.platform.LocalSpeaker
import com.file.transfer.document.babygames.platform.Speaker
import com.file.transfer.document.babygames.i18n.AppLanguage
import com.file.transfer.document.babygames.i18n.LocalLanguage
import com.file.transfer.document.babygames.i18n.tr
import com.file.transfer.document.babygames.i18n.trf
import com.file.transfer.document.babygames.ui.components.BabyButton
import com.file.transfer.document.babygames.ui.components.BackChevron
import com.file.transfer.document.babygames.ui.components.BouncingEmoji
import com.file.transfer.document.babygames.ui.components.Confetti
import com.file.transfer.document.babygames.ui.components.FloatingBubbles
import com.file.transfer.document.babygames.ui.components.RoundIconButton
import com.file.transfer.document.babygames.ui.components.SparkleBurst
import com.file.transfer.document.babygames.ui.components.VisualView
import com.file.transfer.document.babygames.ui.components.asTextSize
import com.file.transfer.document.babygames.ui.theme.BabyColors
import com.file.transfer.document.babygames.ui.theme.darken
import com.file.transfer.document.babygames.ui.theme.lighten
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import com.file.transfer.document.babygames.model.forLevel

private val praises = listOf("Great job!", "Well done!", "Awesome!", "Super star!", "You did it!", "Amazing!")

@Composable
fun GameScreen(
    category: GameCategory,
    level: Int,
    onBack: () -> Unit,
    onLevelComplete: () -> Unit,
    onNextLevel: (() -> Unit)?,
) {
    val speaker = LocalSpeaker.current
    val language = LocalLanguage.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val hitSlop = with(LocalDensity.current) { 16.dp.toPx() }
    val background = Brush.verticalGradient(
        listOf(category.startColor.copy(alpha = 0.28f).compositeOver(Color.White), BabyColors.Cream),
    )

    BoxWithConstraints(Modifier.fillMaxSize().background(background)) {
        // Boards grow with the level; phones top out at four pairs so cards stay big.
        val maxPairs = if (minOf(maxWidth, maxHeight) >= 600.dp) 5 else 4
        val rounds = remember(level, maxPairs) { RoundGenerator.forLevel(category, level, maxPairs) }
        val totalRounds = rounds.size
        val compact = maxWidth < 600.dp || maxHeight < 480.dp

        var roundIndex by remember(level) { mutableIntStateOf(0) }
        var roundSerial by remember { mutableIntStateOf(0) }
        val round = rounds[roundIndex.coerceIn(0, totalRounds - 1)]
        val matched = remember(round) { mutableStateListOf<String>() }
        val targetBounds = remember(round) { mutableStateMapOf<String, Rect>() }
        val shakes = remember(round) { mutableStateMapOf<String, Int>() }
        var hoverId by remember(round) { mutableStateOf<String?>(null) }
        var celebrate by remember(round) { mutableStateOf(false) }
        val praise = remember(round) { praises.random() }
        val isFinalRound = roundIndex >= totalRounds - 1
        val completedRounds = roundIndex + if (celebrate) 1 else 0

        LaunchedEffect(round) {
            delay(450)
            speaker.speak(category.voicePrompt)
        }

        fun targetAt(point: Offset): String? = targetBounds.entries
            .filter { it.key !in matched }
            .firstOrNull { it.value.inflate(hitSlop).contains(point) }
            ?.key

        fun handleDrop(pair: MatchPair, point: Offset): Boolean {
            hoverId = null
            val targetId = targetAt(point) ?: return false
            if (targetId != pair.id) {
                shakes[targetId] = (shakes[targetId] ?: 0) + 1
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                speaker.speak("Oops! Try again")
                return false
            }
            matched.add(pair.id)
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            speaker.say(pair, language)
            if (matched.size == round.targets.size) {
                scope.launch {
                    delay(1100)
                    celebrate = true
                    if (isFinalRound) {
                        speaker.speak(trf("Level %1 complete!", language, level.toString()))
                        onLevelComplete()
                    } else {
                        speaker.speak(praise)
                    }
                }
            }
            return true
        }

        fun startRound(index: Int) {
            roundIndex = index
            roundSerial++
        }

        FloatingBubbles(Modifier.fillMaxSize(), count = 8)

        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            GameTopBar(category, level, completedRounds, totalRounds, compact, onBack)
            InstructionBanner(
                text = tr(category.instruction),
                compact = compact,
                onSpeak = { speaker.speak(category.instruction) },
            )
            key(roundSerial, level) {
                PlayBoard(
                    round = round,
                    matched = matched,
                    hoverId = hoverId,
                    shakes = shakes,
                    accent = category.startColor,
                    enabled = !celebrate,
                    onTargetPositioned = { id, rect -> targetBounds[id] = rect },
                    onPickUp = { pair ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        speaker.say(pair, language)
                    },
                    onMove = { point -> hoverId = targetAt(point) },
                    onDrop = { pair, point -> handleDrop(pair, point) },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
        }

        CelebrationOverlay(
            visible = celebrate,
            isFinal = isFinalRound,
            level = level,
            praise = praise,
            accent = category.startColor,
            onNext = { startRound(roundIndex + 1) },
            onNextLevel = onNextLevel,
            onReplay = { startRound(0) },
            onHome = onBack,
        )
    }
}

@Composable
private fun GameTopBar(
    category: GameCategory,
    level: Int,
    completed: Int,
    total: Int,
    compact: Boolean,
    onBack: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = if (compact) 6.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundIconButton(onClick = onBack, dim = if (compact) 48.dp else 60.dp) {
            BackChevron(Modifier.size(if (compact) 24.dp else 30.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = "${category.emoji} ${trf("Level %1", level.toString())}",
            modifier = Modifier.weight(1f),
            color = category.startColor.darken(0.3f),
            fontSize = if (compact) 24.sp else 34.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            Modifier
                .background(Color.White.copy(alpha = 0.9f), RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            repeat(total) { i ->
                val earned = i < completed
                Text(
                    text = "★",
                    color = if (earned) BabyColors.Sun.darken(0.08f) else BabyColors.InkSoft.copy(alpha = 0.25f),
                    fontSize = if (compact) 20.sp else 28.sp,
                    fontWeight = FontWeight.Black,
                )
            }
        }
    }
}

@Composable
private fun InstructionBanner(text: String, compact: Boolean, onSpeak: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .background(Color.White.copy(alpha = 0.9f), RoundedCornerShape(28.dp))
                .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                modifier = Modifier.weight(1f),
                color = BabyColors.Ink,
                fontSize = if (compact) 16.sp else 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(8.dp))
            RoundIconButton(onClick = onSpeak, dim = if (compact) 40.dp else 52.dp, background = BabyColors.Sky) {
                Text("🔊", fontSize = if (compact) 18.sp else 24.sp)
            }
        }
    }
}

/**
 * Lays out targets and draggable items in two lanes. It measures both a "rows" layout (targets
 * above items) and a "columns" layout (targets beside items) and picks whichever gives bigger
 * cards, so phones in portrait, phones in landscape and tablets all get the largest touch targets.
 */
@Composable
private fun PlayBoard(
    round: Round,
    matched: List<String>,
    hoverId: String?,
    shakes: Map<String, Int>,
    accent: Color,
    enabled: Boolean,
    onTargetPositioned: (String, Rect) -> Unit,
    onPickUp: (MatchPair) -> Unit,
    onMove: (Offset) -> Unit,
    onDrop: (MatchPair, Offset) -> Boolean,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.padding(16.dp)) {
        val n = round.targets.size
        val gap = 14.dp
        val laneGap = 32.dp
        val rowsCell = minOf((maxWidth - gap * (n - 1)) / n, (maxHeight - laneGap) / 2)
        val colsCell = minOf((maxWidth - laneGap) / 2, (maxHeight - gap * (n - 1)) / n)
        val useRows = rowsCell >= colsCell
        val cell = (if (useRows) rowsCell else colsCell).coerceIn(48.dp, 240.dp)

        val targets: @Composable () -> Unit = {
            round.targets.forEach { pair ->
                key(pair.id) {
                    TargetCard(
                        pair = pair,
                        cell = cell,
                        accent = accent,
                        matched = pair.id in matched,
                        hovered = hoverId == pair.id,
                        shakeCount = shakes[pair.id] ?: 0,
                        onPositioned = onTargetPositioned,
                    )
                }
            }
        }
        val items: @Composable () -> Unit = {
            round.items.forEach { pair ->
                key(pair.id) {
                    DraggableItem(
                        pair = pair,
                        cell = cell,
                        matched = pair.id in matched,
                        enabled = enabled,
                        onPickUp = onPickUp,
                        onMove = onMove,
                        onDrop = onDrop,
                    )
                }
            }
        }

        // Items are composed after targets so a dragged item always draws above the targets.
        if (useRows) {
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) { targets() }
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) { items() }
            }
        } else {
            Row(
                Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(gap)) { targets() }
                Column(verticalArrangement = Arrangement.spacedBy(gap)) { items() }
            }
        }
    }
}

@Composable
private fun TargetCard(
    pair: MatchPair,
    cell: Dp,
    accent: Color,
    matched: Boolean,
    hovered: Boolean,
    shakeCount: Int,
    onPositioned: (String, Rect) -> Unit,
) {
    val shake = remember { Animatable(0f) }
    LaunchedEffect(shakeCount) {
        if (shakeCount > 0) {
            for (x in listOf(-12f, 10f, -8f, 6f, -3f, 0f)) shake.animateTo(x, tween(55))
        }
    }
    val hoverScale by animateFloatAsState(
        targetValue = if (hovered) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.5f),
        label = "hover",
    )
    val pop = remember { Animatable(1f) }
    LaunchedEffect(matched) {
        if (matched) {
            pop.snapTo(0.8f)
            pop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 320f))
        }
    }
    val shape = RoundedCornerShape(cell * 0.22f)
    val borderColor = when {
        matched -> BabyColors.Leaf
        hovered -> accent
        else -> accent.copy(alpha = 0.55f)
    }
    val fill = when {
        matched -> BabyColors.Leaf.lighten(0.85f)
        hovered -> accent.lighten(0.82f)
        else -> Color.White
    }

    Box(
        Modifier
            .size(cell)
            .onGloballyPositioned { onPositioned(pair.id, it.boundsInRoot()) }
            .graphicsLayer {
                translationX = shake.value.dp.toPx()
                val s = hoverScale * pop.value
                scaleX = s
                scaleY = s
            }
            .shadow(if (hovered) 12.dp else 3.dp, shape)
            .background(fill, shape)
            .drawBehind {
                val stroke = 3.dp.toPx()
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(size.minDimension * 0.22f),
                    style = Stroke(
                        width = stroke,
                        pathEffect = if (matched) null else PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 7.dp.toPx())),
                    ),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        VisualView(if (matched) pair.revealed else pair.target, cell * 0.82f)
        if (matched) {
            SparkleBurst(Modifier.matchParentSize())
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(cell * 0.04f)
                    .size(cell * 0.22f)
                    .background(BabyColors.Leaf, CircleShape)
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "✓",
                    color = Color.White,
                    fontSize = (cell * 0.13f).asTextSize(),
                    fontWeight = FontWeight.Black,
                )
            }
        }
    }
}

@Composable
private fun DraggableItem(
    pair: MatchPair,
    cell: Dp,
    matched: Boolean,
    enabled: Boolean,
    onPickUp: (MatchPair) -> Unit,
    onMove: (Offset) -> Unit,
    onDrop: (MatchPair, Offset) -> Boolean,
) {
    // Gesture coroutines outlive recompositions, so always call the latest callbacks.
    val currentOnPickUp by rememberUpdatedState(onPickUp)
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnDrop by rememberUpdatedState(onDrop)
    val currentEnabled by rememberUpdatedState(enabled)

    var home by remember { mutableStateOf(Offset.Zero) }
    var drag by remember { mutableStateOf(Offset.Zero) }
    var dragging by remember { mutableStateOf(false) }
    var returnJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val wiggle = remember { Animatable(0f) }
    val lift by animateFloatAsState(
        targetValue = if (dragging) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.5f),
        label = "lift",
    )

    fun returnHome() {
        val start = drag
        returnJob = scope.launch {
            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
            ) { value, _ -> drag = start * (1f - value) }
        }
    }

    Box(
        Modifier
            .size(cell)
            .zIndex(if (dragging || drag != Offset.Zero) 10f else 0f)
            .onGloballyPositioned { home = it.boundsInRoot().center },
        contentAlignment = Alignment.Center,
    ) {
        if (matched) {
            // Empty "slot" so the lane keeps its shape after the item has been placed.
            Box(
                Modifier
                    .size(cell * 0.4f)
                    .border(3.dp, BabyColors.Ink.copy(alpha = 0.08f), CircleShape),
            )
        } else {
            Box(
                Modifier
                    .pointerInput(pair.id) {
                        detectTapGestures(
                            onTap = {
                                if (!currentEnabled) return@detectTapGestures
                                currentOnPickUp(pair)
                                scope.launch {
                                    for (r in listOf(-10f, 8f, -6f, 4f, 0f)) wiggle.animateTo(r, tween(70))
                                }
                            },
                        )
                    }
                    .pointerInput(pair.id) {
                        detectDragGestures(
                            onDragStart = {
                                if (!currentEnabled) return@detectDragGestures
                                returnJob?.cancel()
                                dragging = true
                                currentOnPickUp(pair)
                            },
                            onDragEnd = {
                                if (!dragging) return@detectDragGestures
                                dragging = false
                                if (currentOnDrop(pair, home + drag)) drag = Offset.Zero else returnHome()
                            },
                            onDragCancel = {
                                if (!dragging) return@detectDragGestures
                                dragging = false
                                returnHome()
                            },
                            onDrag = { change, amount ->
                                if (!dragging) return@detectDragGestures
                                change.consume()
                                drag += amount
                                currentOnMove(home + drag)
                            },
                        )
                    }
                    .graphicsLayer {
                        translationX = drag.x
                        translationY = drag.y
                        scaleX = lift
                        scaleY = lift
                        rotationZ = wiggle.value
                    },
                contentAlignment = Alignment.Center,
            ) {
                ItemBubble(pair.item, cell * 0.86f, lifted = dragging)
            }
        }
    }
}

@Composable
private fun ItemBubble(visual: Visual, dim: Dp, lifted: Boolean) {
    val shape = RoundedCornerShape(percent = 30)
    Box(
        Modifier
            .size(dim)
            .shadow(if (lifted) 16.dp else 5.dp, shape)
            .background(Color.White, shape)
            .border(3.dp, BabyColors.Sky, shape),
        contentAlignment = Alignment.Center,
    ) {
        VisualView(visual, dim * 0.84f)
    }
}

@Composable
private fun CelebrationOverlay(
    visible: Boolean,
    isFinal: Boolean,
    level: Int,
    praise: String,
    accent: Color,
    onNext: () -> Unit,
    onNextLevel: (() -> Unit)?,
    onReplay: () -> Unit,
    onHome: () -> Unit,
) {
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f))
                // Swallow taps so the board underneath can't be used while celebrating.
                .pointerInput(Unit) { detectTapGestures { } },
            contentAlignment = Alignment.Center,
        ) {
            Confetti(Modifier.fillMaxSize())
            val pop = remember { Animatable(0.6f) }
            LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 300f)) }
            val cardShape = RoundedCornerShape(36.dp)
            Column(
                Modifier
                    .safeDrawingPadding()
                    .padding(20.dp)
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = pop.value
                        scaleY = pop.value
                    }
                    .shadow(16.dp, cardShape)
                    .background(Color.White, cardShape)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BouncingEmoji(if (isFinal) "🏆" else "🎉", 84.dp)
                Text(
                    text = tr(if (isFinal) "Hooray!" else praise),
                    color = accent.darken(0.2f),
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (isFinal) trf("Level %1 complete!", level.toString()) else tr("Ready for the next one?"),
                    color = BabyColors.InkSoft,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                PoppingStars()
                Spacer(Modifier.height(16.dp))
                if (isFinal) {
                    if (onNextLevel != null) {
                        BabyButton("${tr("Next level")}  ➜", BabyColors.Leaf, onNextLevel)
                        Spacer(Modifier.height(10.dp))
                    }
                    BabyButton(tr("Play again"), if (onNextLevel != null) BabyColors.Sun.darken(0.15f) else BabyColors.Leaf, onReplay)
                    Spacer(Modifier.height(10.dp))
                    BabyButton(tr("Levels"), BabyColors.Ocean, onHome)
                } else {
                    BabyButton("${tr("Next")}  ➜", BabyColors.Leaf, onNext)
                    Spacer(Modifier.height(10.dp))
                    BabyButton(tr("Levels"), BabyColors.Ocean, onHome)
                }
            }
        }
    }
}

@Composable
private fun PoppingStars() {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        repeat(3) { i ->
            val scale = remember { Animatable(0f) }
            LaunchedEffect(Unit) {
                delay(200L + i * 180L)
                scale.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 260f))
            }
            Text(
                text = "⭐",
                fontSize = if (i == 1) 52.sp else 40.sp,
                modifier = Modifier.graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                },
            )
        }
    }
}

/** Speaks a matched pair in the app language; the ABC game always uses English letters. */
private fun Speaker.say(pair: MatchPair, language: AppLanguage) {
    when {
        pair.id.startsWith("abc-") -> speakEnglish(pair.speech)
        pair.parts.isNotEmpty() -> speak(trf(pair.speech, language, *pair.parts.map { tr(it, language) }.toTypedArray()))
        else -> speak(pair.speech)
    }
}
