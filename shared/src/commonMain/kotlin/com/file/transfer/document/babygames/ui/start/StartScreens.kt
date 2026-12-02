package com.file.transfer.document.babygames.ui.start

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.file.transfer.document.babygames.i18n.AppLanguage
import com.file.transfer.document.babygames.i18n.tr
import com.file.transfer.document.babygames.ui.components.BabyButton
import com.file.transfer.document.babygames.ui.components.BackChevron
import com.file.transfer.document.babygames.ui.components.BouncingEmoji
import com.file.transfer.document.babygames.ui.components.FloatingBubbles
import com.file.transfer.document.babygames.ui.components.RoundIconButton
import com.file.transfer.document.babygames.ui.theme.BabyColors
import com.file.transfer.document.babygames.ui.theme.darken
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val SPLASH_MILLIS = 5_000

/** Animated launch screen; calls [onFinished] after [SPLASH_MILLIS]. */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val finished by rememberUpdatedState(onFinished)
    val progress = remember { Animatable(0f) }
    val logo = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { logo.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 120f)) }
        progress.animateTo(1f, tween(SPLASH_MILLIS, easing = LinearEasing))
        finished()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF8FD3FF), BabyColors.Sky, Color(0xFFFFE7F1)))),
        contentAlignment = Alignment.Center,
    ) {
        FloatingBubbles(Modifier.fillMaxSize(), count = 18)
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
            val short = maxHeight < 480.dp
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(24.dp)
                    .graphicsLayer {
                        scaleX = 0.5f + 0.5f * logo.value
                        scaleY = 0.5f + 0.5f * logo.value
                        alpha = logo.value.coerceIn(0f, 1f)
                    },
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("🎈", "🧸", "🎨").forEachIndexed { i, e ->
                        BouncingEmoji(e, if (short) 56.dp else if (i == 1) 120.dp else 76.dp, periodMillis = 700 + i * 150)
                    }
                }
                Spacer(Modifier.height(12.dp))
                val title = buildAnnotatedString {
                    tr("Baby Games").forEachIndexed { i, ch ->
                        withStyle(SpanStyle(color = BabyColors.playful[i % BabyColors.playful.size].darken(0.05f))) {
                            append(ch)
                        }
                    }
                }
                Text(
                    text = title,
                    fontSize = if (short) 40.sp else 56.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    style = TextStyle(shadow = Shadow(Color.White, Offset(0f, 6f), 0f)),
                )
                Text(
                    tr("Let's play and learn!"),
                    color = BabyColors.InkSoft,
                    fontSize = if (short) 18.sp else 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(if (short) 16.dp else 36.dp))
                // Chunky progress bar with a car driving along it.
                Box(
                    Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth(0.8f)
                        .height(26.dp)
                        .shadow(4.dp, RoundedCornerShape(50))
                        .background(Color.White, RoundedCornerShape(50))
                        .padding(4.dp),
                ) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress.value.coerceAtLeast(0.06f))
                            .background(
                                Brush.horizontalGradient(listOf(BabyColors.Coral, BabyColors.Sun, BabyColors.Leaf, BabyColors.Ocean)),
                                RoundedCornerShape(50),
                            ),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(tr("Loading fun…"), color = BabyColors.Ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

/**
 * Language picker. Tapping a card previews the language immediately (the screen re-translates
 * and greets the child in that language); [onConfirm] saves it.
 */
@Composable
fun LanguageScreen(
    selected: AppLanguage,
    firstRun: Boolean,
    onPick: (AppLanguage) -> Unit,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BabyColors.SkyDeep, BabyColors.Sky, BabyColors.Cream))),
    ) {
        FloatingBubbles(Modifier.fillMaxSize(), count = 10)
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val compact = maxWidth < 600.dp || maxHeight < 480.dp
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = if (compact) 6.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!firstRun) {
                        RoundIconButton(onClick = onBack, dim = if (compact) 48.dp else 60.dp) {
                            BackChevron(Modifier.size(if (compact) 24.dp else 30.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                    }
                    BouncingEmoji("🌍", if (compact) 44.dp else 60.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        tr("Choose your language"),
                        modifier = Modifier.weight(1f),
                        color = BabyColors.Ink,
                        fontSize = if (compact) 24.sp else 34.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(if (compact) 150.dp else 190.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(AppLanguage.entries, key = { it.code }) { lang ->
                        LanguageCard(lang, lang == selected, compact) { onPick(lang) }
                    }
                }
                Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                    BabyButton("${selected.flag}  ${tr("Let's go!")}", BabyColors.Leaf, onConfirm)
                }
            }
        }
    }
}

@Composable
private fun LanguageCard(lang: AppLanguage, selected: Boolean, compact: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(if (selected) 1.04f else 1f, spring(dampingRatio = 0.45f), label = "lang")
    val shape = RoundedCornerShape(26.dp)
    Box(
        Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(if (selected) 10.dp else 4.dp, shape)
            .background(if (selected) Color(0xFFFFF1BF) else Color.White, shape)
            .border(if (selected) 4.dp else 0.dp, if (selected) BabyColors.Tangerine else Color.Transparent, shape)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(vertical = if (compact) 12.dp else 18.dp, horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(lang.flag, fontSize = if (compact) 40.sp else 52.sp)
            Text(
                lang.nativeName,
                color = BabyColors.Ink,
                fontSize = if (compact) 20.sp else 24.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(lang.englishName, color = BabyColors.InkSoft, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        if (selected) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(28.dp)
                    .background(BabyColors.Leaf, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("✓", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}
