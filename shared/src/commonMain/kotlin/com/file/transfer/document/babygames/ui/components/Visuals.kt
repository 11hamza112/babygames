package com.file.transfer.document.babygames.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.file.transfer.document.babygames.i18n.tr
import com.file.transfer.document.babygames.model.ShapeType
import com.file.transfer.document.babygames.model.Visual
import com.file.transfer.document.babygames.ui.theme.BabyColors
import com.file.transfer.document.babygames.ui.theme.darken
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

/** Converts a Dp size to a text size that ignores the user's font scale, so art scales with its box. */
@Composable
fun Dp.asTextSize(): TextUnit = with(LocalDensity.current) { this@asTextSize.toSp() }

@Composable
fun VisualView(visual: Visual, dim: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(dim), contentAlignment = Alignment.Center) {
        when (visual) {
            is Visual.Emoji -> EmojiVisual(visual, dim)
            is Visual.Glyph -> GlyphVisual(visual, dim)
            is Visual.PaintBlob -> PaintBlobVisual(visual.color, dim)
            is Visual.PaintBucket -> PaintBucketVisual(visual, dim)
            is Visual.ShapeVisual -> ShapeVisualView(visual, dim)
            is Visual.CountGroup -> CountGroupVisual(visual, dim)
            is Visual.Picture -> PictureVisual(visual, dim)
        }
    }
}

@Composable
fun EmojiText(emoji: String, box: Dp, modifier: Modifier = Modifier) {
    Text(
        text = emoji,
        modifier = modifier,
        fontSize = (box * 0.68f).asTextSize(),
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
    )
}

/** Paints everything drawn by the content in a single flat [color], keeping its outline. */
fun Modifier.silhouette(color: Color): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(color, blendMode = BlendMode.SrcIn)
    }

@Composable
private fun VisualLabel(text: String, dim: Dp, color: Color = BabyColors.Ink) {
    val label = tr(text)
    Text(
        text = label,
        color = color,
        fontSize = (dim * minOf(0.14f, 1.3f / (label.length + 1))).asTextSize(),
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun EmojiVisual(v: Visual.Emoji, dim: Dp) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        val box = if (v.label != null) dim * 0.72f else dim
        Box(Modifier.size(box), contentAlignment = Alignment.Center) {
            EmojiText(
                emoji = v.emoji,
                box = box,
                modifier = if (v.silhouette) Modifier.silhouette(BabyColors.Ink.copy(alpha = 0.55f)) else Modifier,
            )
        }
        if (v.label != null) VisualLabel(v.label, dim)
    }
}

@Composable
private fun GlyphVisual(v: Visual.Glyph, dim: Dp) {
    val scale = if (v.text.length > 1) 0.5f else 0.62f
    Text(
        text = v.text,
        color = v.color,
        fontSize = (dim * scale).asTextSize(),
        fontWeight = FontWeight.Black,
        textAlign = TextAlign.Center,
        maxLines = 1,
        style = TextStyle(
            shadow = Shadow(
                color = v.color.darken(0.4f).copy(alpha = 0.35f),
                offset = Offset(0f, 5f),
                blurRadius = 6f,
            ),
        ),
    )
}

@Composable
private fun PaintBlobVisual(color: Color, dim: Dp) {
    val needsOutline = color.luminance() > 0.85f
    Canvas(Modifier.size(dim)) {
        val r = size.minDimension * 0.32f
        val c = center
        val splats = listOf(
            Offset(-0.95f, -0.55f) to 0.34f,
            Offset(0.92f, -0.7f) to 0.26f,
            Offset(1.02f, 0.45f) to 0.32f,
            Offset(-0.85f, 0.85f) to 0.24f,
            Offset(0.15f, 1.18f) to 0.2f,
        )
        val outline = Stroke(width = 2.5f * density)
        // soft drop shadow
        drawCircle(Color.Black.copy(alpha = 0.12f), r, c + Offset(0f, r * 0.14f))
        splats.forEach { (o, s) ->
            val p = c + o * r
            drawCircle(color, r * s, p)
            if (needsOutline) drawCircle(BabyColors.Ink.copy(alpha = 0.25f), r * s, p, style = outline)
        }
        drawCircle(color, r, c)
        if (needsOutline) drawCircle(BabyColors.Ink.copy(alpha = 0.25f), r, c, style = outline)
        drawOval(
            Color.White.copy(alpha = 0.6f),
            topLeft = c + Offset(-r * 0.6f, -r * 0.62f),
            size = Size(r * 0.55f, r * 0.34f),
        )
    }
}

@Composable
private fun PaintBucketVisual(v: Visual.PaintBucket, dim: Dp) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Canvas(Modifier.size(dim * 0.74f)) { drawBucket(v.color, v.filled) }
        VisualLabel(
            text = v.name,
            dim = dim,
            color = if (v.color.luminance() > 0.6f) BabyColors.Ink else v.color.darken(0.1f),
        )
    }
}

private fun DrawScope.drawBucket(color: Color, filled: Boolean) {
    val w = size.width
    val h = size.height
    val metal = Color(0xFFEFF3F8)
    val metalDark = Color(0xFFCBD3DE)
    val line = BabyColors.Ink.copy(alpha = 0.22f)

    drawArc(
        color = BabyColors.Ink.copy(alpha = 0.35f),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(w * 0.22f, h * 0.04f),
        size = Size(w * 0.56f, h * 0.5f),
        style = Stroke(width = w * 0.035f, cap = StrokeCap.Round),
    )

    val body = Path().apply {
        moveTo(w * 0.16f, h * 0.32f)
        lineTo(w * 0.84f, h * 0.32f)
        lineTo(w * 0.74f, h * 0.96f)
        lineTo(w * 0.26f, h * 0.96f)
        close()
    }
    drawPath(body, metal)
    clipPath(body) {
        drawRect(color, topLeft = Offset(0f, h * 0.52f), size = Size(w, h * 0.22f))
        drawRect(line, topLeft = Offset(-2f, h * 0.52f), size = Size(w + 4f, h * 0.22f), style = Stroke(w * 0.012f))
    }
    drawPath(body, line, style = Stroke(width = w * 0.018f, join = StrokeJoin.Round))

    drawOval(metalDark, topLeft = Offset(w * 0.12f, h * 0.24f), size = Size(w * 0.76f, h * 0.16f))
    drawOval(
        if (filled) color else Color(0xFF8F9BAD),
        topLeft = Offset(w * 0.17f, h * 0.265f),
        size = Size(w * 0.66f, h * 0.11f),
    )
    if (filled) {
        if (color.luminance() > 0.85f) {
            drawOval(line, topLeft = Offset(w * 0.17f, h * 0.265f), size = Size(w * 0.66f, h * 0.11f), style = Stroke(w * 0.012f))
        }
        drawOval(Color.White.copy(alpha = 0.5f), topLeft = Offset(w * 0.3f, h * 0.285f), size = Size(w * 0.18f, h * 0.035f))
        drawRoundRect(
            color,
            topLeft = Offset(w * 0.62f, h * 0.33f),
            size = Size(w * 0.07f, h * 0.2f),
            cornerRadius = CornerRadius(w * 0.035f),
        )
        drawCircle(color, w * 0.05f, Offset(w * 0.655f, h * 0.53f))
    }
}

@Composable
private fun ShapeVisualView(v: Visual.ShapeVisual, dim: Dp) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        val box = if (v.label != null) dim * 0.74f else dim
        Canvas(Modifier.size(box)) {
            val s = size.minDimension
            val path = shapePath(v.shape, size)
            if (v.outline) {
                drawPath(path, v.color.copy(alpha = 0.07f))
                drawPath(
                    path,
                    v.color.copy(alpha = 0.5f),
                    style = Stroke(
                        width = s * 0.035f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(s * 0.07f, s * 0.05f)),
                    ),
                )
            } else {
                translate(top = s * 0.03f) { drawPath(path, Color.Black.copy(alpha = 0.13f)) }
                drawPath(path, v.color)
                drawPath(path, Color.White.copy(alpha = 0.5f), style = Stroke(width = s * 0.025f, join = StrokeJoin.Round))
            }
        }
        if (v.label != null) VisualLabel(v.label, dim)
    }
}

/** Builds the outline of [type], centred in a box of [size]. */
fun shapePath(type: ShapeType, size: Size): Path {
    val s = size.minDimension * 0.9f
    val ox = (size.width - s) / 2f
    val oy = (size.height - s) / 2f
    val path = Path()
    when (type) {
        ShapeType.Circle -> path.addOval(Rect(ox, oy, ox + s, oy + s))
        ShapeType.Square -> {
            val i = s * 0.1f
            path.addRoundRect(RoundRect(ox + i, oy + i, ox + s - i, oy + s - i, CornerRadius(s * 0.06f)))
        }
        ShapeType.Rectangle -> path.addRoundRect(
            RoundRect(ox, oy + s * 0.22f, ox + s, oy + s * 0.78f, CornerRadius(s * 0.05f)),
        )
        ShapeType.Oval -> path.addOval(Rect(ox, oy + s * 0.18f, ox + s, oy + s * 0.82f))
        ShapeType.Triangle -> path.apply {
            moveTo(ox + s / 2f, oy + s * 0.06f)
            lineTo(ox + s, oy + s * 0.92f)
            lineTo(ox, oy + s * 0.92f)
            close()
        }
        ShapeType.Diamond -> path.apply {
            moveTo(ox + s / 2f, oy)
            lineTo(ox + s * 0.84f, oy + s / 2f)
            lineTo(ox + s / 2f, oy + s)
            lineTo(ox + s * 0.16f, oy + s / 2f)
            close()
        }
        ShapeType.Star -> path.star(ox + s / 2f, oy + s * 0.54f, s * 0.5f, s * 0.21f, points = 5)
        ShapeType.Pentagon -> path.regularPolygon(ox + s / 2f, oy + s * 0.54f, s * 0.5f, sides = 5)
        ShapeType.Hexagon -> path.regularPolygon(ox + s / 2f, oy + s / 2f, s * 0.5f, sides = 6)
        ShapeType.Heart -> path.apply {
            moveTo(ox + s * 0.5f, oy + s * 0.92f)
            cubicTo(ox + s * 0.1f, oy + s * 0.65f, ox, oy + s * 0.28f, ox + s * 0.25f, oy + s * 0.13f)
            cubicTo(ox + s * 0.4f, oy + s * 0.05f, ox + s * 0.5f, oy + s * 0.18f, ox + s * 0.5f, oy + s * 0.27f)
            cubicTo(ox + s * 0.5f, oy + s * 0.18f, ox + s * 0.6f, oy + s * 0.05f, ox + s * 0.75f, oy + s * 0.13f)
            cubicTo(ox + s, oy + s * 0.28f, ox + s * 0.9f, oy + s * 0.65f, ox + s * 0.5f, oy + s * 0.92f)
            close()
        }
    }
    return path
}

private fun Path.star(cx: Float, cy: Float, outer: Float, inner: Float, points: Int) {
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outer else inner
        val a = -PI / 2 + i * PI / points
        val x = cx + r * cos(a).toFloat()
        val y = cy + r * sin(a).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun Path.regularPolygon(cx: Float, cy: Float, r: Float, sides: Int) {
    for (i in 0 until sides) {
        val a = -PI / 2 + i * 2 * PI / sides
        val x = cx + r * cos(a).toFloat()
        val y = cy + r * sin(a).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

@Composable
private fun CountGroupVisual(v: Visual.CountGroup, dim: Dp) {
    val cols = when {
        v.count <= 3 -> v.count
        v.count == 4 -> 2
        v.count <= 9 -> 3
        else -> 4
    }.coerceAtLeast(1)
    val rows = ceil(v.count / cols.toFloat()).toInt()
    val area = if (v.showNumber) dim * 0.7f else dim * 0.92f
    val cell = minOf(dim * 0.92f / cols, area / rows)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        for (r in 0 until rows) {
            Row {
                val start = r * cols
                for (i in start until minOf(start + cols, v.count)) {
                    Box(Modifier.size(cell), contentAlignment = Alignment.Center) {
                        EmojiText(v.emoji, cell)
                    }
                }
            }
        }
        if (v.showNumber) {
            Text(
                text = "${v.count}",
                color = BabyColors.Ocean,
                fontSize = (dim * 0.2f).asTextSize(),
                fontWeight = FontWeight.Black,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PictureVisual(v: Visual.Picture, dim: Dp) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        val box = dim * 0.68f
        Box(Modifier.size(box), contentAlignment = Alignment.Center) { EmojiText(v.emoji, box) }
        val word = buildAnnotatedString {
            withStyle(SpanStyle(color = BabyColors.Coral)) {
                append(if (v.revealed) v.word.first().toString() else "_")
            }
            withStyle(SpanStyle(color = BabyColors.Ink)) { append(v.word.drop(1)) }
        }
        Text(
            text = word,
            fontSize = (dim * minOf(0.16f, 1.4f / (v.word.length + 1))).asTextSize(),
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}
