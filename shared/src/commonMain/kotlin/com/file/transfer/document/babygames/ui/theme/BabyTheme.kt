package com.file.transfer.document.babygames.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight

object BabyColors {
    val SkyDeep = Color(0xFFBDE6FF)
    val Sky = Color(0xFFE8F6FF)
    val Cream = Color(0xFFFFF8E7)
    val Ink = Color(0xFF3D3A5C)
    val InkSoft = Color(0xFF7A7799)

    val Coral = Color(0xFFFF6B6B)
    val Tangerine = Color(0xFFFF9F1C)
    val Sun = Color(0xFFFFD93D)
    val Leaf = Color(0xFF6BCB77)
    val Mint = Color(0xFF4ECDC4)
    val Ocean = Color(0xFF3D8BFF)
    val Grape = Color(0xFF9B5DE5)
    val Bubblegum = Color(0xFFFF70A6)

    val playful = listOf(Coral, Tangerine, Sun, Leaf, Mint, Ocean, Grape, Bubblegum)
}

fun Color.darken(fraction: Float = 0.2f): Color = lerp(this, Color.Black, fraction)
fun Color.lighten(fraction: Float = 0.8f): Color = lerp(this, Color.White, fraction)

@Composable
fun BabyTheme(content: @Composable () -> Unit) {
    val base = Typography()
    val typography = Typography(
        displayLarge = base.displayLarge.copy(fontWeight = FontWeight.Black),
        displayMedium = base.displayMedium.copy(fontWeight = FontWeight.Black),
        headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Bold),
        bodyLarge = base.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
        bodyMedium = base.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
    )
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = BabyColors.Ocean,
            onPrimary = Color.White,
            secondary = BabyColors.Bubblegum,
            onSecondary = Color.White,
            tertiary = BabyColors.Sun,
            background = BabyColors.Sky,
            onBackground = BabyColors.Ink,
            surface = Color.White,
            onSurface = BabyColors.Ink,
        ),
        typography = typography,
        content = content,
    )
}
