package com.media.downloader.feature.history.presentation

import android.app.Application
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.media.downloader.feature.history.domain.model.DownloadedMediaItem
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class PlaybackUiState(
    val currentFilePath: String? = null,
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
)

@Inject
class DownloadedMediaPlaybackController(
    application: Application,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val player: ExoPlayer = ExoPlayer.Builder(application).build()

    private val _playbackState = MutableStateFlow(PlaybackUiState())
    val playbackState: StateFlow<PlaybackUiState> = _playbackState.asStateFlow()

    init {
        scope.launch {
            while (true) {
                val currentPath = _playbackState.value.currentFilePath
                if (currentPath != null) {
                    _playbackState.value = _playbackState.value.copy(
                        isPlaying = player.isPlaying,
                        currentPositionMs = player.currentPosition.coerceAtLeast(0L),
                        durationMs = player.duration.takeIf { it > 0L } ?: _playbackState.value.durationMs,
                    )
                }
                delay(300)
            }
        }
    }

    fun playOrToggle(item: DownloadedMediaItem) {
        val currentState = _playbackState.value
        if (currentState.currentFilePath == item.filePath) {
            if (player.isPlaying) {
                player.pause()
            } else {
                player.play()
            }
            _playbackState.value = currentState.copy(isPlaying = player.isPlaying)
            return
        }

        val mediaItem = MediaItem.Builder()
            .setUri(Uri.fromFile(File(item.filePath)))
            .setMimeType(item.mimeType)
            .build()
        player.setMediaItem(mediaItem)
        player.prepare()
        player.play()
        _playbackState.value = PlaybackUiState(
            currentFilePath = item.filePath,
            isPlaying = true,
            currentPositionMs = 0L,
            durationMs = item.durationMs,
        )
    }

    fun stop() {
        player.stop()
        player.clearMediaItems()
        _playbackState.value = PlaybackUiState()
    }

    fun release() {
        scope.cancel()
        player.release()
    }
}
