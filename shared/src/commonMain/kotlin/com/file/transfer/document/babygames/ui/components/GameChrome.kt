package com.file.transfer.document.babygames.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.file.transfer.document.babygames.i18n.tr
import com.file.transfer.document.babygames.ui.theme.BabyColors
import com.file.transfer.document.babygames.ui.theme.darken
import kotlinx.coroutines.delay

/** Back button, colourful title and an optional badge (score, moves…) for mini-games. */
@Composable
fun ActivityTopBar(
    title: String,
    color: Color,
    compact: Boolean,
    onBack: () -> Unit,
    badge: String? = null,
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
            text = title,
            modifier = Modifier.weight(1f),
            color = color.darken(0.3f),
            fontSize = if (compact) 24.sp else 34.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (badge != null) {
            Text(
                text = badge,
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                color = BabyColors.Ink,
                fontSize = if (compact) 18.sp else 24.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
            )
        }
    }
}

/** Full-screen "you won" card with confetti, used by the mini-games. */
@Composable
fun WinOverlay(
    visible: Boolean,
    title: String,
    subtitle: String,
    accent: Color,
    onReplay: () -> Unit,
    onHome: () -> Unit,
    onNext: (() -> Unit)? = null,
    homeLabel: String = "Home",
) {
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f))
                .pointerInput(Unit) { detectTapGestures { } },
            contentAlignment = Alignment.Center,
        ) {
            Confetti(Modifier.fillMaxSize())
            val pop = remember { Animatable(0.6f) }
            LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 300f)) }
            val shape = RoundedCornerShape(36.dp)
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
                    .shadow(16.dp, shape)
                    .background(Color.White, shape)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BouncingEmoji("🏆", 84.dp)
                Text(title, color = accent.darken(0.2f), fontSize = 34.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                Text(subtitle, color = BabyColors.InkSoft, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                    repeat(3) { i ->
                        val scale = remember { Animatable(0f) }
                        LaunchedEffect(Unit) {
                            delay(200L + i * 180L)
                            scale.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 260f))
                        }
                        Text(
                            "⭐",
                            fontSize = if (i == 1) 52.sp else 40.sp,
                            modifier = Modifier.graphicsLayer {
                                scaleX = scale.value
                                scaleY = scale.value
                            },
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (onNext != null) {
                    BabyButton("${tr("Next level")}  ➜", BabyColors.Leaf, onNext)
                    Spacer(Modifier.height(10.dp))
                }
                BabyButton(tr("Play again"), if (onNext != null) BabyColors.Sun.darken(0.15f) else BabyColors.Leaf, onReplay)
                Spacer(Modifier.height(10.dp))
                BabyButton(tr(homeLabel), BabyColors.Ocean, onHome)
            }
        }
    }
}
