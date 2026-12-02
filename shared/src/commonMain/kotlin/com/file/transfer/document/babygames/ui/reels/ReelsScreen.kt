package com.file.transfer.document.babygames.ui.reels

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.file.transfer.document.babygames.i18n.tr
import com.file.transfer.document.babygames.model.CartoonChannel
import com.file.transfer.document.babygames.model.CartoonRepository
import com.file.transfer.document.babygames.model.Reel
import com.file.transfer.document.babygames.platform.FullscreenEffect
import com.file.transfer.document.babygames.platform.LocalSpeaker
import com.file.transfer.document.babygames.platform.PlatformBackHandler
import com.file.transfer.document.babygames.platform.ReelVideoPlayer
import com.file.transfer.document.babygames.platform.VideoStatus
import com.file.transfer.document.babygames.platform.rememberVideoPreloader
import com.file.transfer.document.babygames.ui.components.BabyButton
import com.file.transfer.document.babygames.ui.components.BouncingEmoji
import com.file.transfer.document.babygames.ui.theme.BabyColors
import com.file.transfer.document.babygames.ui.theme.darken
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.math.abs

private val Night = Color(0xFF14123A)

/**
 * TikTok-style vertical feed of public-domain cartoons. Pages come from [CartoonRepository],
 * which the app warms at launch, and the next two videos are always prefetched.
 */
@Composable
fun ReelsScreen(
    fullscreen: Boolean,
    onFullscreenChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val speaker = LocalSpeaker.current
    var channelName by rememberSaveable { mutableStateOf(CartoonChannel.Funny.name) }
    val channel = CartoonChannel.valueOf(channelName)
    var muted by rememberSaveable { mutableStateOf(false) }
    val liked = remember { mutableStateListOf<String>() }

    FullscreenEffect(fullscreen)
    PlatformBackHandler(enabled = fullscreen) { onFullscreenChange(false) }

    Box(modifier.fillMaxSize().background(if (fullscreen) Color.Black else Night)) {
        key(channel) {
            ChannelFeed(
                channel = channel,
                muted = muted,
                liked = liked,
                fullscreen = fullscreen,
                onToggleMute = { muted = !muted },
                onFullscreenChange = onFullscreenChange,
            )
        }
        if (!fullscreen) {
            ChannelHeader(
                selected = channel,
                onSelect = {
                    if (it != channel) {
                        channelName = it.name
                        speaker.speak(it.title)
                    }
                },
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

@Composable
private fun ChannelHeader(selected: CartoonChannel, onSelect: (CartoonChannel) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent)))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(bottom = 14.dp),
    ) {
        Text(
            text = "📺 " + tr("Cartoons"),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(CartoonChannel.entries, key = { it.name }) { c ->
                val isSelected = c == selected
                val scale by animateFloatAsState(if (isSelected) 1.06f else 1f, spring(dampingRatio = 0.5f), label = "chip")
                Text(
                    text = "${c.emoji} ${tr(c.title)}",
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(50))
                        .background(if (isSelected) c.color else Color.White.copy(alpha = 0.18f))
                        .border(2.dp, if (isSelected) Color.White else Color.Transparent, RoundedCornerShape(50))
                        .clickable { onSelect(c) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ChannelFeed(
    channel: CartoonChannel,
    muted: Boolean,
    liked: SnapshotStateList<String>,
    fullscreen: Boolean,
    onToggleMute: () -> Unit,
    onFullscreenChange: (Boolean) -> Unit,
) {
    val preloader = rememberVideoPreloader()
    val reels = remember { mutableStateListOf<Reel>() }
    var page by remember { mutableIntStateOf(0) }
    var hasMore by remember { mutableStateOf(true) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var request by remember { mutableIntStateOf(0) }
    val pagerState = rememberPagerState { reels.size }
    val scope = rememberCoroutineScope()

    LaunchedEffect(request) {
        if (!hasMore) return@LaunchedEffect
        loading = true
        failed = false
        try {
            var added = 0
            while (added == 0 && hasMore) {
                val result = CartoonRepository.page(channel, page + 1)
                page++
                hasMore = result.hasMore
                val fresh = result.reels.filter { r -> reels.none { it.id == r.id } }
                reels.addAll(fresh)
                added = fresh.size
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
        } finally {
            loading = false
        }
    }

    // Keep the next two cartoons downloading, and fetch the next page before the end.
    LaunchedEffect(pagerState.currentPage, reels.size) {
        val current = pagerState.currentPage
        (current + 1..current + 2).forEach { i -> reels.getOrNull(i)?.let { preloader.preload(it.videoUrl) } }
    }
    LaunchedEffect(pagerState.currentPage, reels.size, loading, failed) {
        if (!loading && !failed && hasMore && reels.isNotEmpty() && reels.size - pagerState.currentPage <= 3) {
            request++
        }
    }

    when {
        reels.isEmpty() && failed -> FeedMessage(
            emoji = "📡",
            title = "Oh no! No internet",
            subtitle = "Ask a grown-up to connect to Wi-Fi, then try again.",
            action = "Try again",
            onAction = { request++ },
        )

        reels.isEmpty() && (loading || hasMore) -> FeedMessage(emoji = channel.emoji, title = "Loading cartoons…", subtitle = "")

        reels.isEmpty() -> FeedMessage(emoji = "🔭", title = "No cartoons here yet", subtitle = "Pick another topic at the top!")

        else -> VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            key = { reels[it].id },
            beyondViewportPageCount = 1,
        ) { index ->
            val reel = reels[index]
            ReelPageView(
                reel = reel,
                active = pagerState.currentPage == index && !pagerState.isScrollInProgress,
                loadVideo = abs(pagerState.currentPage - index) <= 1,
                muted = muted,
                liked = reel.id in liked,
                isLast = index == reels.lastIndex,
                fullscreen = fullscreen,
                onToggleLike = { if (reel.id in liked) liked.remove(reel.id) else liked.add(reel.id) },
                onToggleMute = onToggleMute,
                onFullscreenChange = onFullscreenChange,
                onNext = {
                    scope.launch {
                        if (index < reels.lastIndex) pagerState.animateScrollToPage(index + 1)
                    }
                },
            )
        }
    }
}

@Composable
private fun ReelPageView(
    reel: Reel,
    active: Boolean,
    loadVideo: Boolean,
    muted: Boolean,
    liked: Boolean,
    isLast: Boolean,
    fullscreen: Boolean,
    onToggleLike: () -> Unit,
    onToggleMute: () -> Unit,
    onFullscreenChange: (Boolean) -> Unit,
    onNext: () -> Unit,
) {
    val speaker = LocalSpeaker.current
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val resumed = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    var paused by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(VideoStatus.Loading) }
    var heartBurst by remember { mutableIntStateOf(0) }
    var readingAloud by remember { mutableStateOf(false) }

    LaunchedEffect(active) {
        if (active) {
            paused = false
            readingAloud = false
        }
    }

    val readAloud = {
        readingAloud = true
        speaker.speakEnglish(reel.title)
    }
    val like = {
        if (!liked) heartBurst++
        onToggleLike()
    }
    val video: @Composable (Modifier) -> Unit = { mod ->
        VideoArea(
            reel = reel,
            url = if (loadVideo) reel.videoUrl else null,
            status = status,
            playing = active && !paused && resumed,
            muted = muted || readingAloud,
            paused = paused,
            onStatus = { status = it },
            onTap = { paused = !paused },
            onDoubleTap = { if (!liked) like() },
            heartBurst = heartBurst,
            modifier = mod,
        )
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(
                if (fullscreen) {
                    Brush.verticalGradient(listOf(Color.Black, Color.Black))
                } else {
                    Brush.verticalGradient(listOf(Night, reel.channel.color.darken(0.6f), Night))
                },
            ),
    ) {
        val wide = maxWidth > maxHeight
        when {
            fullscreen -> {
                video(Modifier.fillMaxSize())
                Row(
                    Modifier
                        .align(Alignment.TopEnd)
                        .safeDrawingPadding()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ActionButton(if (muted) "🔇" else "🔊", null, dim = 48.dp, onClick = onToggleMute)
                    ActionButton("✖️", null, dim = 48.dp) { onFullscreenChange(false) }
                }
            }

            wide -> Row(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            ) {
                video(Modifier.weight(1f).fillMaxHeight().padding(top = 96.dp, bottom = 12.dp))
                Column(
                    Modifier
                        .widthIn(max = 380.dp)
                        .fillMaxWidth(0.4f)
                        .fillMaxHeight()
                        .padding(top = 96.dp, end = 12.dp, bottom = 12.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    ReelInfo(reel)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActionButton(if (liked) "❤️" else "🤍", "Like", onClick = like)
                        ActionButton(if (muted) "🔇" else "🔊", if (muted) "Muted" else "Sound", onClick = onToggleMute)
                        ActionButton("⛶", "Full screen") { onFullscreenChange(true) }
                        if (!isLast) ActionButton("⬇️", "Next", onClick = onNext)
                    }
                }
            }

            else -> {
                video(Modifier.fillMaxSize())
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))))
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .padding(start = 14.dp, end = 84.dp, top = 40.dp, bottom = 16.dp),
                ) {
                    ReelInfo(reel)
                }
                Column(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .padding(end = 10.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ActionButton(if (liked) "❤️" else "🤍", "Like", onClick = like)
                    ActionButton(if (muted) "🔇" else "🔊", if (muted) "Muted" else "Sound", onClick = onToggleMute)
                    ActionButton("⛶", "Full screen") { onFullscreenChange(true) }
                    ActionButton("🗣️", "Read", onClick = readAloud)
                    if (!isLast) ActionButton("⬇️", "Next", onClick = onNext)
                }
            }
        }
    }
}

@Composable
private fun VideoArea(
    reel: Reel,
    url: String?,
    status: VideoStatus,
    playing: Boolean,
    muted: Boolean,
    paused: Boolean,
    onStatus: (VideoStatus) -> Unit,
    onTap: () -> Unit,
    onDoubleTap: () -> Unit,
    heartBurst: Int,
    modifier: Modifier = Modifier,
) {
    val tap by rememberUpdatedState(onTap)
    val doubleTap by rememberUpdatedState(onDoubleTap)
    Box(
        modifier.pointerInput(Unit) {
            detectTapGestures(onTap = { tap() }, onDoubleTap = { doubleTap() })
        },
        contentAlignment = Alignment.Center,
    ) {
        if (url != null) {
            ReelVideoPlayer(
                url = url,
                playing = playing,
                muted = muted,
                modifier = Modifier.fillMaxSize(),
                onStatus = onStatus,
            )
        }
        val failed = status == VideoStatus.Error
        when {
            failed -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🙈", fontSize = 64.sp)
                Text(
                    tr("This cartoon can't play.\nSwipe up for the next one!"),
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }

            url == null || status == VideoStatus.Loading -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BouncingEmoji(reel.channel.emoji, 72.dp)
                Text(tr("Loading…"), color = Color.White.copy(alpha = 0.85f), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
        AnimatedVisibility(visible = paused && !failed, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
            Box(
                Modifier.size(96.dp).background(Color.Black.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("▶", color = Color.White, fontSize = 48.sp)
            }
        }
        if (heartBurst > 0) {
            key(heartBurst) { HeartPop() }
        }
    }
}

@Composable
private fun HeartPop() {
    val scale = remember { Animatable(0.2f) }
    val alpha = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        scale.animateTo(1.4f, spring(dampingRatio = 0.4f, stiffness = 300f))
        alpha.animateTo(0f)
    }
    Text(
        "❤️",
        fontSize = 110.sp,
        modifier = Modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
            this.alpha = alpha.value
        },
    )
}

@Composable
private fun ReelInfo(reel: Reel) {
    Column {
        Text(
            text = "${reel.channel.emoji} ${tr(reel.channel.title)}",
            modifier = Modifier
                .background(reel.channel.color, RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 4.dp),
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = reel.title,
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (reel.description.isNotBlank()) {
            Text(
                text = reel.description,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ActionButton(emoji: String, label: String?, dim: Dp = 52.dp, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val bump = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(dim)
                .graphicsLayer {
                    scaleX = bump.value
                    scaleY = bump.value
                }
                .background(Color.White.copy(alpha = 0.2f), CircleShape)
                .border(2.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                .clickable(interactionSource = interaction, indication = null) {
                    scope.launch {
                        bump.snapTo(0.8f)
                        bump.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 400f))
                    }
                    onClick()
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(emoji, fontSize = (dim.value * 0.48f).sp, color = Color.White)
        }
        if (label != null) {
            Text(tr(label), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
    }
}

@Composable
private fun FeedMessage(
    emoji: String,
    title: String,
    subtitle: String,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BouncingEmoji(emoji, 96.dp)
        Spacer(Modifier.height(12.dp))
        Text(tr(title), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        if (subtitle.isNotEmpty()) {
            Text(
                tr(subtitle),
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
        }
        if (action != null) {
            Spacer(Modifier.height(20.dp))
            BabyButton(tr(action), BabyColors.Leaf, onAction)
        }
    }
}
