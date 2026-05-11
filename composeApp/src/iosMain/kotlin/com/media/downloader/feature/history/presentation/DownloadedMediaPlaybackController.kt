package com.media.downloader.feature.history.presentation

import com.media.downloader.feature.history.domain.model.DownloadedMediaItem
import com.media.downloader.feature.history.domain.repository.DownloadedMediaRepository
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import com.media.downloader.app.di.AppScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import platform.AVFoundation.*
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMake
import platform.Foundation.NSURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.darwin.NSObject

@Inject
@SingleIn(AppScope::class)
@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
actual class DownloadedMediaPlaybackController(
    private val repository: DownloadedMediaRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var avPlayer: AVPlayer? = null
    private var timeObserver: Any? = null

    private val _playbackState = MutableStateFlow(PlaybackUiState())
    actual val playbackState: StateFlow<PlaybackUiState> = _playbackState.asStateFlow()

    actual fun playOrToggle(item: DownloadedMediaItem) {
        val currentState = _playbackState.value
        if (currentState.currentFilePath == item.filePath) {
            val player = avPlayer ?: return
            if (player.rate > 0) {
                player.pause()
            } else {
                player.play()
            }
            _playbackState.value = currentState.copy(isPlaying = player.rate > 0)
            return
        }

        stop()

        val url = NSURL.fileURLWithPath(item.filePath)
        val playerItem = AVPlayerItem(uRL = url)
        val player = AVPlayer(playerItem = playerItem)
        avPlayer = player

        if (item.lastPositionMs > 0 && item.lastPositionMs < item.durationMs) {
            val cmTime = CMTimeMake(item.lastPositionMs, 1000)
            player.seekToTime(cmTime)
        }

        player.play()

        _playbackState.value = PlaybackUiState(
            currentFilePath = item.filePath,
            isPlaying = true,
            currentPositionMs = item.lastPositionMs,
            durationMs = item.durationMs,
        )

        startTimeObserver(player, item)
    }

    private fun startTimeObserver(player: AVPlayer, item: DownloadedMediaItem) {
        val interval = CMTimeMake(1, 1) // 1 second
        timeObserver = player.addPeriodicTimeObserverForInterval(interval, null) { time ->
            val positionMs = (CMTimeGetSeconds(time) * 1000).toLong()
            _playbackState.value = _playbackState.value.copy(
                isPlaying = player.rate > 0,
                currentPositionMs = positionMs,
                durationMs = item.durationMs
            )

            if (player.rate > 0) {
                scope.launch {
                    repository.updateLastPosition(item.filePath, positionMs)
                }
            }
        }
    }

    actual fun stop() {
        avPlayer?.pause()
        timeObserver?.let { avPlayer?.removeTimeObserver(it) }
        timeObserver = null
        avPlayer = null
        _playbackState.value = PlaybackUiState()
    }

    actual fun release() {
        stop()
        scope.cancel()
    }

    actual fun share(item: DownloadedMediaItem) {
        val url = NSURL.fileURLWithPath(item.filePath)
        val controller = UIActivityViewController(
            activityItems = listOf(url),
            applicationActivities = null
        )

        val rootViewController = UIApplication.sharedApplication.keyWindow?.rootViewController
        rootViewController?.presentViewController(controller, animated = true, completion = null)
    }
}
