@file:OptIn(ExperimentalLayoutApi::class)

package com.file.transfer.document.babygames.ui.draw

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.file.transfer.document.babygames.model.ShapeType
import com.file.transfer.document.babygames.platform.LocalSpeaker
import com.file.transfer.document.babygames.i18n.LocalLanguage
import com.file.transfer.document.babygames.i18n.tr
import com.file.transfer.document.babygames.i18n.trf
import com.file.transfer.document.babygames.ui.components.RoundIconButton
import com.file.transfer.document.babygames.ui.components.shapePath
import com.file.transfer.document.babygames.ui.theme.BabyColors
import com.file.transfer.document.babygames.ui.theme.darken

/** Positions are stored as fractions of the paper so drawings survive rotation and resizing. */
private sealed interface Mark {
    data class Line(val points: List<Offset>, val color: Color, val width: Float, val rainbow: Boolean, val eraser: Boolean) : Mark
    data class Sticker(val emoji: String, val at: Offset, val scale: Float) : Mark
}

private enum class Tool(val emoji: String, val label: String) {
    Brush("🖌️", "Brush"),
    Rainbow("🌈", "Rainbow"),
    Sticker("⭐", "Stickers"),
    Eraser("🧽", "Eraser"),
}

private data class NamedInk(val name: String, val color: Color)

private val inks = listOf(
    NamedInk("Red", Color(0xFFFF3B3B)),
    NamedInk("Orange", Color(0xFFFF9500)),
    NamedInk("Yellow", Color(0xFFFFD60A)),
    NamedInk("Green", Color(0xFF34C759)),
    NamedInk("Sky blue", Color(0xFF4ECDC4)),
    NamedInk("Blue", Color(0xFF1E7BFF)),
    NamedInk("Purple", Color(0xFF9B5DE5)),
    NamedInk("Pink", Color(0xFFFF6FB5)),
    NamedInk("Brown", Color(0xFF8B5A2B)),
    NamedInk("Black", Color(0xFF2B2B2B)),
)

private val stickers = listOf("⭐", "❤️", "🌸", "🦋", "🐶", "🐱", "🌈", "☀️", "🚗", "🎈", "🍎", "🐠", "🦄", "🌙")

/** Things to trace: a faint dotted guide drawn under the child's lines. */
private sealed interface Guide {
    val label: String

    data object None : Guide {
        override val label = "✏️"
    }

    data class Shape(val type: ShapeType) : Guide {
        override val label = type.title
    }

    data class Letter(val char: String) : Guide {
        override val label = char
    }
}

private val guides: List<Guide> = listOf(Guide.None) +
    listOf(ShapeType.Circle, ShapeType.Star, ShapeType.Heart, ShapeType.Triangle, ShapeType.Square).map { Guide.Shape(it) } +
    listOf("A", "B", "C", "1", "2", "3").map { Guide.Letter(it) }

private val brushSizes = listOf(0.012f, 0.025f, 0.045f)

@Composable
fun DrawScreen(modifier: Modifier = Modifier) {
    val speaker = LocalSpeaker.current
    val language = LocalLanguage.current
    val marks = remember { mutableStateListOf<Mark>() }
    var current by remember { mutableStateOf<Mark.Line?>(null) }
    var tool by rememberSaveable { mutableStateOf(Tool.Brush) }
    var inkIndex by rememberSaveable { mutableStateOf(5) }
    var sizeIndex by rememberSaveable { mutableStateOf(1) }
    var stickerIndex by rememberSaveable { mutableStateOf(0) }
    var guideIndex by rememberSaveable { mutableStateOf(0) }

    val ink = inks[inkIndex]
    val guide = guides[guideIndex]

    val chooseTool: (Tool) -> Unit = {
        tool = it
        speaker.speak(it.label)
    }
    val tools: @Composable (Boolean) -> Unit = { vertical ->
        ToolPanel(
            vertical = vertical,
            tool = tool,
            inkIndex = inkIndex,
            sizeIndex = sizeIndex,
            stickerIndex = stickerIndex,
            onTool = chooseTool,
            onInk = {
                inkIndex = it
                if (tool == Tool.Eraser || tool == Tool.Sticker) tool = Tool.Brush
                speaker.speak(inks[it].name)
            },
            onSize = { sizeIndex = it },
            onSticker = {
                stickerIndex = it
                tool = Tool.Sticker
            },
        )
    }

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFFFE7F1), BabyColors.Cream))),
    ) {
        val wide = maxWidth > maxHeight && maxWidth >= 560.dp
        val compact = maxHeight < 480.dp || maxWidth < 400.dp
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
        ) {
            DrawHeader(
                compact = compact,
                canUndo = marks.isNotEmpty(),
                onUndo = { if (marks.isNotEmpty()) marks.removeAt(marks.lastIndex) },
                onClear = {
                    marks.clear()
                    speaker.speak("All clean!")
                },
            )
            GuidePicker(
                selected = guideIndex,
                onSelect = {
                    guideIndex = it
                    val g = guides[it]
                    speaker.speak(if (g is Guide.None) "Free drawing" else trf("Trace the %1", language, tr(g.label, language)))
                },
            )
            val paper: @Composable (Modifier) -> Unit = { mod ->
                Paper(
                    marks = marks,
                    current = current,
                    guide = guide,
                    tool = tool,
                    ink = ink.color,
                    brush = brushSizes[sizeIndex],
                    sticker = stickers[stickerIndex],
                    onStroke = { current = it },
                    onCommit = { mark ->
                        marks.add(mark)
                        current = null
                    },
                    modifier = mod,
                )
            }
            if (wide) {
                Row(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    paper(Modifier.weight(1f).fillMaxHeight())
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.width(230.dp).fillMaxHeight().verticalScroll(rememberScrollState())) { tools(true) }
                }
            } else {
                paper(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp))
                tools(false)
            }
        }
    }
}

@Composable
private fun DrawHeader(compact: Boolean, canUndo: Boolean, onUndo: () -> Unit, onClear: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = if (compact) 4.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "🎨 " + tr("Art Studio"),
            modifier = Modifier.weight(1f),
            color = BabyColors.Bubblegum.darken(0.25f),
            fontSize = if (compact) 24.sp else 32.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
        )
        RoundIconButton(onClick = onUndo, dim = if (compact) 46.dp else 54.dp) {
            Text("↩️", fontSize = 22.sp, modifier = Modifier.graphicsLayer { alpha = if (canUndo) 1f else 0.35f })
        }
        Spacer(Modifier.width(10.dp))
        RoundIconButton(onClick = onClear, dim = if (compact) 46.dp else 54.dp) {
            Text("🗑️", fontSize = 22.sp)
        }
    }
}

@Composable
private fun GuidePicker(selected: Int, onSelect: (Int) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(guides.size) { i ->
            val g = guides[i]
            val on = i == selected
            Box(
                Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (on) BabyColors.Bubblegum else Color.White)
                    .clickable { onSelect(i) }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                when (g) {
                    is Guide.Shape -> Canvas(Modifier.size(24.dp)) {
                        drawPath(shapePath(g.type, size), if (on) Color.White else BabyColors.Ink, style = Stroke(2.5.dp.toPx()))
                    }

                    else -> Text(
                        if (g is Guide.None) "✏️ " + tr("Free") else g.label,
                        color = if (on) Color.White else BabyColors.Ink,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
        }
    }
}

@Composable
private fun Paper(
    marks: List<Mark>,
    current: Mark.Line?,
    guide: Guide,
    tool: Tool,
    ink: Color,
    brush: Float,
    sticker: String,
    onStroke: (Mark.Line?) -> Unit,
    onCommit: (Mark) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val shape = RoundedCornerShape(28.dp)
    val toolState = rememberUpdatedState(tool)
    val inkState = rememberUpdatedState(ink)
    val brushState = rememberUpdatedState(brush)
    val stickerState = rememberUpdatedState(sticker)
    val commit = rememberUpdatedState(onCommit)
    val stroke = rememberUpdatedState(onStroke)

    Box(
        modifier
            .shadow(8.dp, shape)
            .background(Color.White, shape)
            .clip(shape),
    ) {
        Canvas(Modifier.fillMaxSize()) { drawGuide(guide, textMeasurer) }
        Canvas(
            Modifier
                .fillMaxSize()
                // Offscreen so the eraser can punch through to the white paper underneath.
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .pointerInput(Unit) {
                    detectTapGestures { p ->
                        val at = Offset(p.x / size.width, p.y / size.height)
                        if (toolState.value == Tool.Sticker) {
                            commit.value(Mark.Sticker(stickerState.value, at, 1f))
                        } else {
                            commit.value(newLine(listOf(at), toolState.value, inkState.value, brushState.value))
                        }
                    }
                }
                .pointerInput(Unit) {
                    var points = mutableListOf<Offset>()
                    detectDragGestures(
                        onDragStart = { p ->
                            if (toolState.value == Tool.Sticker) return@detectDragGestures
                            points = mutableListOf(Offset(p.x / size.width, p.y / size.height))
                            stroke.value(newLine(points.toList(), toolState.value, inkState.value, brushState.value))
                        },
                        onDragEnd = {
                            if (points.isNotEmpty()) {
                                commit.value(newLine(points.toList(), toolState.value, inkState.value, brushState.value))
                                points = mutableListOf()
                            }
                        },
                        onDragCancel = {
                            if (points.isNotEmpty()) commit.value(newLine(points.toList(), toolState.value, inkState.value, brushState.value))
                            points = mutableListOf()
                        },
                    ) { change, _ ->
                        if (toolState.value == Tool.Sticker || points.isEmpty()) return@detectDragGestures
                        change.consume()
                        points.add(Offset(change.position.x / size.width, change.position.y / size.height))
                        stroke.value(newLine(points.toList(), toolState.value, inkState.value, brushState.value))
                    }
                },
        ) {
            marks.forEach { drawMark(it, textMeasurer) }
            current?.let { drawMark(it, textMeasurer) }
        }
    }
}

private fun newLine(points: List<Offset>, tool: Tool, ink: Color, brush: Float) = Mark.Line(
    points = points,
    color = ink,
    width = if (tool == Tool.Eraser) brush * 2.2f else brush,
    rainbow = tool == Tool.Rainbow,
    eraser = tool == Tool.Eraser,
)

private fun DrawScope.drawGuide(guide: Guide, textMeasurer: androidx.compose.ui.text.TextMeasurer) {
    val guideColor = Color(0xFFB8B5D6)
    val dash = PathEffect.dashPathEffect(floatArrayOf(18f, 14f))
    when (guide) {
        Guide.None -> Unit
        is Guide.Shape -> {
            val side = size.minDimension * 0.7f
            translate((size.width - side) / 2, (size.height - side) / 2) {
                drawPath(
                    shapePath(guide.type, Size(side, side)),
                    guideColor,
                    style = Stroke(width = size.minDimension * 0.018f, pathEffect = dash, cap = StrokeCap.Round),
                )
            }
        }

        is Guide.Letter -> {
            val fontPx = size.minDimension * 0.75f
            val layout = textMeasurer.measure(
                guide.char,
                TextStyle(fontSize = (fontPx / density).sp, fontWeight = FontWeight.Black, color = guideColor.copy(alpha = 0.35f)),
            )
            drawText(
                layout,
                topLeft = Offset((size.width - layout.size.width) / 2, (size.height - layout.size.height) / 2),
            )
        }
    }
}

private fun DrawScope.drawMark(mark: Mark, textMeasurer: androidx.compose.ui.text.TextMeasurer) {
    val unit = size.minDimension
    when (mark) {
        is Mark.Sticker -> {
            val layout = textMeasurer.measure(mark.emoji, TextStyle(fontSize = (unit * 0.12f * mark.scale / density).sp))
            drawText(
                layout,
                topLeft = Offset(
                    mark.at.x * size.width - layout.size.width / 2,
                    mark.at.y * size.height - layout.size.height / 2,
                ),
            )
        }

        is Mark.Line -> {
            val w = mark.width * unit
            val pts = mark.points.map { Offset(it.x * size.width, it.y * size.height) }
            val blend = if (mark.eraser) BlendMode.Clear else BlendMode.SrcOver
            if (pts.size == 1) {
                drawCircle(if (mark.rainbow) Color.hsv(0f, 0.75f, 1f) else mark.color, w / 2, pts[0], blendMode = blend)
                return
            }
            if (mark.rainbow) {
                for (i in 1 until pts.size) {
                    drawLine(
                        Color.hsv((i * 7f) % 360f, 0.75f, 1f),
                        pts[i - 1],
                        pts[i],
                        strokeWidth = w,
                        cap = StrokeCap.Round,
                    )
                }
            } else {
                val path = Path().apply {
                    moveTo(pts[0].x, pts[0].y)
                    for (i in 1 until pts.size) {
                        val mid = (pts[i - 1] + pts[i]) / 2f
                        quadraticTo(pts[i - 1].x, pts[i - 1].y, mid.x, mid.y)
                    }
                    lineTo(pts.last().x, pts.last().y)
                }
                drawPath(
                    path,
                    mark.color,
                    style = Stroke(width = w, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    blendMode = blend,
                )
            }
        }
    }
}

@Composable
private fun ToolPanel(
    vertical: Boolean,
    tool: Tool,
    inkIndex: Int,
    sizeIndex: Int,
    stickerIndex: Int,
    onTool: (Tool) -> Unit,
    onInk: (Int) -> Unit,
    onSize: (Int) -> Unit,
    onSticker: (Int) -> Unit,
) {
    val panelShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = if (vertical) 28.dp else 0.dp, bottomEnd = if (vertical) 28.dp else 0.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.92f), panelShape)
            .padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Tools + brush sizes
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tool.entries.forEach { t -> ToolButton(t.emoji, selected = t == tool, dim = if (vertical) 44.dp else 50.dp) { onTool(t) } }
        }
        if (tool == Tool.Sticker) {
            ChipRow(vertical) {
                stickers.forEachIndexed { i, s ->
                    ToolButton(s, selected = i == stickerIndex, dim = 46.dp) { onSticker(i) }
                }
            }
        } else {
            ChipRow(vertical) {
                inks.forEachIndexed { i, ink ->
                    val on = i == inkIndex && tool == Tool.Brush
                    val scale by animateFloatAsState(if (on) 1.18f else 1f, spring(dampingRatio = 0.45f), label = "ink")
                    Box(
                        Modifier
                            .size(40.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .shadow(if (on) 6.dp else 2.dp, CircleShape)
                            .background(ink.color, CircleShape)
                            .border(if (on) 4.dp else 2.dp, Color.White, CircleShape)
                            .clickable(remember { MutableInteractionSource() }, indication = null) { onInk(i) },
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                brushSizes.indices.forEach { i ->
                    val on = i == sizeIndex
                    Box(
                        Modifier
                            .size(44.dp)
                            .background(if (on) BabyColors.Sky else Color.Transparent, CircleShape)
                            .border(2.dp, if (on) BabyColors.Ocean else BabyColors.Sky, CircleShape)
                            .clickable(remember { MutableInteractionSource() }, indication = null) { onSize(i) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.size(8.dp + 8.dp * i).background(BabyColors.Ink, CircleShape))
                    }
                }
            }
        }
    }
}

/** Wraps chips into a horizontally scrolling row, or a wrapping grid in the side panel. */
@Composable
private fun ChipRow(vertical: Boolean, content: @Composable () -> Unit) {
    if (vertical) {
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) { content() }
    } else {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) { content() }
    }
}

@Composable
private fun ToolButton(emoji: String, selected: Boolean, dim: Dp, onClick: () -> Unit) {
    val scale by animateFloatAsState(if (selected) 1.12f else 1f, spring(dampingRatio = 0.45f), label = "tool")
    Box(
        Modifier
            .size(dim)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(if (selected) BabyColors.Sun else BabyColors.Sky, RoundedCornerShape(30))
            .border(3.dp, if (selected) BabyColors.Tangerine else Color.Transparent, RoundedCornerShape(30))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(emoji, fontSize = (dim.value * 0.5f).sp)
    }
}
