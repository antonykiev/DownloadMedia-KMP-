package com.media.downloader.feature.history.presentation

import com.media.downloader.feature.history.domain.model.DownloadedMediaItem
import kotlinx.coroutines.flow.StateFlow

data class PlaybackUiState(
    val currentFilePath: String? = null,
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
)

expect class DownloadedMediaPlaybackController {
    val playbackState: StateFlow<PlaybackUiState>
    
    fun playOrToggle(item: DownloadedMediaItem)
    fun stop()
    fun release()
    fun share(item: DownloadedMediaItem)
}
