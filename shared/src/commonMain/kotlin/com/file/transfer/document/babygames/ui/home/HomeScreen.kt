package com.file.transfer.document.babygames.ui.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.file.transfer.document.babygames.model.LEVEL_COUNT
import com.file.transfer.document.babygames.model.GameCategory
import com.file.transfer.document.babygames.i18n.LocalLanguage
import com.file.transfer.document.babygames.i18n.tr
import com.file.transfer.document.babygames.ui.components.BouncingEmoji
import com.file.transfer.document.babygames.ui.components.EmojiText
import com.file.transfer.document.babygames.ui.components.FloatingBubbles
import com.file.transfer.document.babygames.ui.components.RoundIconButton
import com.file.transfer.document.babygames.ui.components.asTextSize
import com.file.transfer.document.babygames.ui.theme.BabyColors
import com.file.transfer.document.babygames.ui.theme.darken

@Composable
fun HomeScreen(
    stars: Map<String, Int>,
    soundOn: Boolean,
    onToggleSound: () -> Unit,
    onLanguage: () -> Unit,
    onOpen: (String) -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BabyColors.SkyDeep, BabyColors.Sky, BabyColors.Cream))),
    ) {
        FloatingBubbles(Modifier.fillMaxSize())
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
        ) {
            val compact = maxWidth < 600.dp
            val short = maxHeight < 480.dp
            val sidePadding = if (compact) 16.dp else 32.dp
            val gap = if (compact) 14.dp else 22.dp
            // Short (landscape phone) screens get small cells so every game fits in one row.
            val minCell = when {
                short -> 120.dp
                compact -> 150.dp
                else -> 200.dp
            }
            Column(Modifier.fillMaxSize()) {
                HomeHeader(
                    compact = compact || short,
                    soundOn = soundOn,
                    onToggleSound = onToggleSound,
                    onLanguage = onLanguage,
                    modifier = Modifier.padding(horizontal = sidePadding, vertical = if (short) 6.dp else 12.dp),
                )
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minCell),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = sidePadding, end = sidePadding, top = 8.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalArrangement = Arrangement.spacedBy(gap),
                ) {
                    item(key = "h-fun", span = { GridItemSpan(maxLineSpan) }) { SectionTitle("🌟 " + tr("Fun Games"), compact) }
                    itemsIndexed(MiniGame.entries, key = { _, g -> g.id }) { index, game ->
                        GameCard(
                            title = game.title,
                            emoji = game.emoji,
                            startColor = game.startColor,
                            endColor = game.endColor,
                            stars = stars[game.id] ?: 0,
                            index = index,
                            onClick = { onOpen(game.id) },
                        )
                    }
                    item(key = "h-drag", span = { GridItemSpan(maxLineSpan) }) { SectionTitle("🧩 " + tr("Drag & Match"), compact) }
                    itemsIndexed(GameCategory.entries, key = { _, c -> c.name }) { index, category ->
                        GameCard(
                            title = category.title,
                            emoji = category.emoji,
                            startColor = category.startColor,
                            endColor = category.endColor,
                            stars = stars[dragGameId(category)] ?: 0,
                            index = index + MiniGame.entries.size,
                            onClick = { onOpen(dragGameId(category)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(
    compact: Boolean,
    soundOn: Boolean,
    onToggleSound: () -> Unit,
    onLanguage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BouncingEmoji("🧸", if (compact) 56.dp else 80.dp)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            val title = buildAnnotatedString {
                tr("Baby Games").forEachIndexed { i, ch ->
                    withStyle(SpanStyle(color = BabyColors.playful[i % BabyColors.playful.size].darken(0.05f))) {
                        append(ch)
                    }
                }
            }
            Text(
                text = title,
                fontSize = if (compact) 34.sp else 50.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = Shadow(Color.White, Offset(0f, 5f), 0f)),
            )
            Text(
                text = "${tr("Let's play and learn!")} 🎈",
                color = BabyColors.InkSoft,
                fontSize = if (compact) 16.sp else 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        RoundIconButton(onClick = onLanguage, dim = if (compact) 52.dp else 64.dp) {
            Text(LocalLanguage.current.flag, fontSize = if (compact) 24.sp else 30.sp)
        }
        Spacer(Modifier.width(10.dp))
        RoundIconButton(onClick = onToggleSound, dim = if (compact) 52.dp else 64.dp) {
            Text(if (soundOn) "🔊" else "🔇", fontSize = if (compact) 24.sp else 30.sp)
        }
    }
}

@Composable
private fun GameCard(
    title: String,
    emoji: String,
    startColor: Color,
    endColor: Color,
    stars: Int,
    index: Int,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.93f else 1f, spring(dampingRatio = 0.5f), label = "cardPress")
    val bounce by rememberInfiniteTransition(label = "cardBounce").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200 + index * 150, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "cardBounceValue",
    )
    val shape = RoundedCornerShape(32.dp)
    BoxWithConstraints(
        Modifier
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(8.dp, shape)
            .clip(shape)
            .background(Brush.linearGradient(listOf(startColor, endColor)))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        val w = maxWidth
        Canvas(Modifier.matchParentSize()) {
            drawCircle(Color.White.copy(alpha = 0.18f), size.width * 0.38f, Offset(size.width * 0.95f, size.height * 0.05f))
            drawCircle(Color.White.copy(alpha = 0.12f), size.width * 0.24f, Offset(size.width * 0.05f, size.height * 0.95f))
        }
        Column(
            Modifier.fillMaxSize().padding(w * 0.07f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "⭐ $stars/$LEVEL_COUNT",
                modifier = Modifier
                    .align(Alignment.End)
                    .background(Color.White.copy(alpha = 0.3f), RoundedCornerShape(50))
                    .padding(horizontal = w * 0.05f, vertical = w * 0.015f),
                color = Color.White,
                fontSize = (w * 0.085f).asTextSize(),
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
            EmojiText(
                emoji = emoji,
                box = w * 0.46f,
                modifier = Modifier.graphicsLayer { translationY = -bounce * (w * 0.05f).toPx() },
            )
            Text(
                text = tr(title),
                color = Color.White,
                fontSize = (w * 0.13f).asTextSize(),
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.2f), Offset(0f, 4f), 6f)),
            )
        }
    }
}

/** Stable ids used for navigation and the star counters. */
fun dragGameId(category: GameCategory) = "drag:${category.name}"

enum class MiniGame(val id: String, val title: String, val emoji: String, val startColor: Color, val endColor: Color) {
    Memory("memory", "Memory", "🃏", Color(0xFF9B5DE5), Color(0xFF3D8BFF)),
    Balloons("balloons", "Pop!", "🎈", Color(0xFFFF6B6B), Color(0xFFFF70A6)),
}

@Composable
private fun SectionTitle(text: String, compact: Boolean) {
    Text(
        text = text,
        modifier = Modifier.padding(top = 4.dp),
        color = BabyColors.Ink,
        fontSize = if (compact) 22.sp else 28.sp,
        fontWeight = FontWeight.Black,
    )
}
