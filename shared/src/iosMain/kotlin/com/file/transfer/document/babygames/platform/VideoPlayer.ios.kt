package com.file.transfer.document.babygames.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitViewController
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.delay
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFoundation.AVLayerVideoGravityResizeAspect
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerItemDidPlayToEndTimeNotification
import platform.AVFoundation.AVPlayerItemStatusFailed
import platform.AVFoundation.AVPlayerItemStatusReadyToPlay
import platform.AVFoundation.AVPlayerTimeControlStatusWaitingToPlayAtSpecifiedRate
import platform.AVFoundation.currentItem
import platform.AVFoundation.muted
import platform.AVFoundation.pause
import platform.AVFoundation.play
import platform.AVFoundation.replaceCurrentItemWithPlayerItem
import platform.AVFoundation.seekToTime
import platform.AVFoundation.timeControlStatus
import platform.AVKit.AVPlayerViewController
import platform.CoreMedia.CMTimeMake
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.UIKit.UIColor

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun ReelVideoPlayer(
    url: String,
    playing: Boolean,
    muted: Boolean,
    modifier: Modifier,
    onStatus: (VideoStatus) -> Unit,
) {
    val status = rememberUpdatedState(onStatus)
    val player = remember(url) {
        // Play sound even when the ring/silent switch is on, like other video apps.
        AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryPlayback, null)
        AVPlayer(uRL = NSURL(string = url))
    }

    DisposableEffect(player) {
        val observer = NSNotificationCenter.defaultCenter.addObserverForName(
            name = AVPlayerItemDidPlayToEndTimeNotification,
            `object` = player.currentItem,
            queue = NSOperationQueue.mainQueue,
        ) { _ ->
            player.seekToTime(CMTimeMake(value = 0, timescale = 1))
            player.play()
        }
        onDispose {
            NSNotificationCenter.defaultCenter.removeObserver(observer)
            player.pause()
            player.replaceCurrentItemWithPlayerItem(null)
        }
    }

    // AVPlayer reports state through KVO; polling keeps this simple and leak-free.
    LaunchedEffect(player) {
        var last: VideoStatus? = null
        while (true) {
            val itemStatus = player.currentItem?.status
            val now = when {
                itemStatus == AVPlayerItemStatusFailed -> VideoStatus.Error
                itemStatus == AVPlayerItemStatusReadyToPlay &&
                    player.timeControlStatus != AVPlayerTimeControlStatusWaitingToPlayAtSpecifiedRate -> VideoStatus.Ready
                else -> VideoStatus.Loading
            }
            if (now != last) {
                last = now
                status.value(now)
            }
            delay(250)
        }
    }

    LaunchedEffect(player, playing) { if (playing) player.play() else player.pause() }
    LaunchedEffect(player, muted) { player.muted = muted }

    UIKitViewController(
        factory = {
            AVPlayerViewController().apply {
                showsPlaybackControls = false
                videoGravity = AVLayerVideoGravityResizeAspect
                view.backgroundColor = UIColor.clearColor
                this.player = player
            }
        },
        modifier = modifier,
        update = { controller -> controller.player = player },
        properties = UIKitInteropProperties(isInteractive = false, isNativeAccessibilityEnabled = false),
    )
}
