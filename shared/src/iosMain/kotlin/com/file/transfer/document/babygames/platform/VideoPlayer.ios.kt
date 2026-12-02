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
import platform.UIKit.UIApplication
import platform.UIKit.UIColor
import platform.UIKit.UIInterfaceOrientationMask
import platform.UIKit.UIInterfaceOrientationMaskLandscape
import platform.UIKit.UIInterfaceOrientationMaskPortrait
import platform.UIKit.UIWindowScene
import platform.UIKit.UIWindowSceneGeometryPreferencesIOS

/** Players created ahead of time start buffering immediately; the reel view adopts them. */
private object PlayerPool {
    private const val MAX = 4
    private val players = LinkedHashMap<String, AVPlayer>()

    fun preload(url: String) {
        if (players.containsKey(url)) return
        val nsUrl = NSURL.URLWithString(url) ?: return
        players[url] = AVPlayer(uRL = nsUrl)
        while (players.size > MAX) {
            val oldest = players.keys.first()
            players.remove(oldest)?.replaceCurrentItemWithPlayerItem(null)
        }
    }

    fun take(url: String): AVPlayer = players.remove(url) ?: AVPlayer(uRL = NSURL(string = url))
}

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
        PlayerPool.take(url)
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

@Composable
actual fun rememberVideoPreloader(): VideoPreloader = remember { VideoPreloader { url -> PlayerPool.preload(url) } }

private fun requestOrientation(mask: UIInterfaceOrientationMask) {
    val scene = UIApplication.sharedApplication.connectedScenes.firstOrNull { it is UIWindowScene } as? UIWindowScene ?: return
    scene.keyWindow?.rootViewController?.setNeedsUpdateOfSupportedInterfaceOrientations()
    scene.requestGeometryUpdateWithPreferences(UIWindowSceneGeometryPreferencesIOS(interfaceOrientations = mask), errorHandler = null)
}

@Composable
actual fun FullscreenEffect(enabled: Boolean) {
    DisposableEffect(enabled) {
        if (enabled) requestOrientation(UIInterfaceOrientationMaskLandscape)
        onDispose { if (enabled) requestOrientation(UIInterfaceOrientationMaskPortrait) }
    }
}
