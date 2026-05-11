package com.media.downloader.feature.history.presentation

import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView
import com.media.downloader.feature.history.domain.model.DownloadedMediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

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
    if (isVideoPlaying) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black, RoundedCornerShape(22.dp)),
        ) {
            AndroidView(
                factory = { context ->
                    PlayerView(context).apply {
                        useController = false // We use our own OverlayActionChip
                        player = playbackController.player
                    }
                },
                update = { playerView ->
                    if (playerView.player != playbackController.player) {
                        playerView.player = playbackController.player
                    }
                },
                onRelease = { playerView ->
                    playerView.player = null
                },
                modifier = Modifier.fillMaxSize(),
            )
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
        return
    }

    val previewBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = item.filePath) {
        value = withContext(Dispatchers.IO) {
            loadPreviewBitmap(
                mediaFilePath = item.filePath,
                previewImagePath = item.previewImagePath,
                isVideo = item.isVideo,
            )
        }
    }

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
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap!!,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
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

private fun loadPreviewBitmap(
    mediaFilePath: String,
    previewImagePath: String?,
    isVideo: Boolean,
): ImageBitmap? {
    previewImagePath
        ?.let(::File)
        ?.takeIf { it.exists() && it.isFile }
        ?.let { file ->
            BitmapFactory.decodeFile(file.absolutePath)?.let { bitmap ->
                return bitmap.asImageBitmap()
            }
        }

    val retriever = MediaMetadataRetriever()
    return runCatching {
        retriever.setDataSource(mediaFilePath)
        val bytes = if (isVideo) null else retriever.embeddedPicture
        val bitmap = when {
            bytes != null -> BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            else -> retriever.getFrameAtTime(0)
        }
        bitmap?.asImageBitmap()
    }.getOrNull().also {
        runCatching { retriever.release() }
    }
}
