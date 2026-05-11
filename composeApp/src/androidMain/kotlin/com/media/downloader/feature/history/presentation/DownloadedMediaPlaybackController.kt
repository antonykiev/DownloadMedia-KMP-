package com.media.downloader.feature.history.presentation

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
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
import java.io.File


@Inject
@SingleIn(AppScope::class)
actual class DownloadedMediaPlaybackController(
    private val application: Application,
    private val repository: DownloadedMediaRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val player: ExoPlayer = ExoPlayer.Builder(application).build()

    private val _playbackState = MutableStateFlow(PlaybackUiState())
    actual val playbackState: StateFlow<PlaybackUiState> = _playbackState.asStateFlow()

    init {
        scope.launch {
            while (true) {
                val currentPath = _playbackState.value.currentFilePath
                if (currentPath != null) {
                    val position = player.currentPosition.coerceAtLeast(0L)
                    val duration = player.duration.takeIf { it > 0L } ?: _playbackState.value.durationMs
                    
                    _playbackState.value = _playbackState.value.copy(
                        isPlaying = player.isPlaying,
                        currentPositionMs = position,
                        durationMs = duration,
                    )

                    if (player.isPlaying) {
                        repository.updateLastPosition(currentPath, position)
                    }
                }
                delay(1000)
            }
        }
    }

    actual fun playOrToggle(item: DownloadedMediaItem) {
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

        player.stop()
        player.clearMediaItems()

        val mediaItem = MediaItem.Builder()
            .setUri(Uri.fromFile(File(item.filePath)))
            .setMimeType(item.mimeType)
            .build()
        
        player.setMediaItem(mediaItem)
        player.prepare()
        if (item.lastPositionMs > 0 && item.lastPositionMs < item.durationMs) {
            player.seekTo(item.lastPositionMs)
        }
        player.play()
        
        _playbackState.value = PlaybackUiState(
            currentFilePath = item.filePath,
            isPlaying = true,
            currentPositionMs = player.currentPosition,
            durationMs = item.durationMs,
        )
    }

    actual fun stop() {
        player.stop()
        player.clearMediaItems()
        _playbackState.value = PlaybackUiState()
    }

    actual fun release() {
        scope.cancel()
        player.release()
    }

    actual fun share(item: DownloadedMediaItem) {
        val file = File(item.filePath)
        val uri = FileProvider.getUriForFile(
            application,
            "${application.packageName}.fileprovider",
            file,
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = item.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooserIntent = Intent.createChooser(shareIntent, "Share file").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        application.startActivity(chooserIntent)
    }
}
