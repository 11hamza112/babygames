package com.file.transfer.document.babygames.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

enum class VideoStatus { Loading, Ready, Error }

/**
 * A chrome-less, looping video surface for the cartoon reels.
 * The video is letterboxed (fit) inside [modifier]; touches pass through to Compose.
 */
@Composable
expect fun ReelVideoPlayer(
    url: String,
    playing: Boolean,
    muted: Boolean,
    modifier: Modifier = Modifier,
    onStatus: (VideoStatus) -> Unit = {},
)

/** Starts downloading the beginning of a video so it plays instantly when the child gets there. */
fun interface VideoPreloader {
    fun preload(url: String)
}

@Composable
expect fun rememberVideoPreloader(): VideoPreloader

/** While [enabled], turns the screen to landscape and hides the system bars. */
@Composable
expect fun FullscreenEffect(enabled: Boolean)
