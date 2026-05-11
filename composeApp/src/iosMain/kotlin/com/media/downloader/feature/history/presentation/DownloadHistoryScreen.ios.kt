package com.media.downloader.feature.history.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.media.downloader.feature.history.domain.model.DownloadedMediaItem

@Composable
actual fun MediaPreview(
    item: DownloadedMediaItem,
    isVideoPlaying: Boolean,
    playbackController: DownloadedMediaPlaybackController,
    isCurrentItem: Boolean,
    isPlaying: Boolean,
    showStop: Boolean,
    onPlayClick: () -> Unit,
    onStopClick: () -> Unit,
) {
    // Basic implementation for iOS, can be expanded to use AVPlayerLayer
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (item.isAudio) "Audio Preview" else "Video Preview",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        PlaybackActionBar(
            isCurrentItem = isCurrentItem,
            isPlaying = isPlaying,
            showStop = showStop,
            onPlayClick = onPlayClick,
            onStopClick = onStopClick,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
        )
    }
}
