package com.file.transfer.document.babygames.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.file.transfer.document.babygames.i18n.tr
import com.file.transfer.document.babygames.ui.theme.BabyColors

enum class MainTab(val emoji: String, val label: String, val color: Color) {
    Games("🎮", "Games", BabyColors.Ocean),
    Cartoons("📺", "Cartoons", BabyColors.Grape),
    Draw("🎨", "Draw", BabyColors.Bubblegum),
}

/** Big, bouncy bottom navigation sized for small fingers. Slimmer on short (landscape) screens. */
@Composable
fun BabyBottomBar(selected: MainTab, onSelect: (MainTab) -> Unit, short: Boolean) {
    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .shadow(16.dp, shape)
            .background(Color.White, shape)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .height(if (short) 56.dp else 76.dp)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MainTab.entries.forEach { tab ->
                TabItem(tab, tab == selected, short, Modifier.weight(1f)) { onSelect(tab) }
            }
        }
    }
}

@Composable
private fun TabItem(tab: MainTab, selected: Boolean, short: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scale by animateFloatAsState(if (selected) 1.15f else 1f, spring(dampingRatio = 0.4f, stiffness = 400f), label = "tabScale")
    val pill by animateColorAsState(if (selected) tab.color.copy(alpha = 0.16f) else Color.Transparent, label = "tabPill")
    val textColor by animateColorAsState(if (selected) tab.color else BabyColors.InkSoft, label = "tabText")
    BoxWithConstraints(
        modifier
            .fillMaxHeight()
            .background(pill, RoundedCornerShape(22.dp))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val emoji: @Composable () -> Unit = {
            Text(
                tab.emoji,
                fontSize = if (short) 22.sp else 26.sp,
                modifier = Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            )
        }
        val label: @Composable () -> Unit = {
            Text(tr(tab.label), color = textColor, fontSize = if (short) 15.sp else 13.sp, fontWeight = FontWeight.Black, maxLines = 1)
        }
        if (short) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                emoji()
                Spacer(Modifier.width(6.dp))
                label()
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                emoji()
                label()
            }
        }
    }
}
