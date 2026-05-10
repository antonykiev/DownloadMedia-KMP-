package com.media.downloader.feature.history.presentation

import android.content.Intent
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.media3.ui.PlayerView
import com.media.downloader.feature.history.domain.model.DownloadedMediaItem
import com.media.downloader.feature.pasteurl.domain.model.DownloadFormatType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun DownloadHistoryRoute(
    viewModel: DownloadHistoryViewModel,
    playbackController: DownloadedMediaPlaybackController,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    DownloadHistoryScreen(
        modifier = modifier,
        state = state,
        playbackState = playbackState,
        playbackController = playbackController,
        onAction = viewModel::onAction,
    )
}

@Composable
fun DownloadHistoryScreen(
    modifier: Modifier = Modifier,
    state: DownloadHistoryUiState,
    playbackState: PlaybackUiState,
    playbackController: DownloadedMediaPlaybackController,
    onAction: (DownloadHistoryAction) -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                        MaterialTheme.colorScheme.background,
                        Color(0xFFFFF0E7),
                    ),
                ),
            ),
    ) {
        when {
            state.isRefreshing && state.items.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            state.isEmpty -> {
                EmptyHistoryCard()
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding(),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(
                        items = state.items,
                        key = { it.filePath },
                    ) { item ->
                        DownloadedMediaCard(
                            item = item,
                            playbackState = playbackState,
                            playbackController = playbackController,
                            onPlayClick = { onAction(DownloadHistoryAction.MediaClicked(item)) },
                            onStopClick = { onAction(DownloadHistoryAction.StopClicked) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHistoryCard() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 3.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "No downloaded media yet",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "This screen shows playable audio and video files saved in the app downloads folder.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DownloadedMediaCard(
    item: DownloadedMediaItem,
    playbackState: PlaybackUiState,
    playbackController: DownloadedMediaPlaybackController,
    onPlayClick: () -> Unit,
    onStopClick: () -> Unit,
) {
    val context = LocalContext.current
    val isCurrentItem = playbackState.currentFilePath == item.filePath
    val isVideoPlaying = isCurrentItem && item.isVideo
    val isAudioPlaying = isCurrentItem && item.isAudio
    val showStop = isCurrentItem
    val progress = if (isCurrentItem && playbackState.durationMs > 0L) {
        (playbackState.currentPositionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onPlayClick)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            MediaPreview(
                item = item,
                isVideoPlaying = isVideoPlaying,
                playbackController = playbackController,
                isCurrentItem = isCurrentItem,
                isPlaying = playbackState.isPlaying,
                showStop = showStop,
                onPlayClick = onPlayClick,
                onStopClick = onStopClick,
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = item.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (item.formatType == DownloadFormatType.Audio) "Audio" else "Video",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = File(item.filePath).name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = {
                        shareDownloadedFile(
                            context = context,
                            item = item,
                        )
                    },
                    modifier = Modifier.align(Alignment.End),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text("Share")
                }
            }
            if (isAudioPlaying) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "${playbackState.currentPositionMs.toDurationLabel()} / ${playbackState.durationMs.toDurationLabel()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaPreview(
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
            shape = RoundedCornerShape(22.dp),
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

@Composable
private fun PlaybackActionBar(
    isCurrentItem: Boolean,
    isPlaying: Boolean,
    showStop: Boolean,
    onPlayClick: () -> Unit,
    onStopClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OverlayActionChip(
            label = if (isCurrentItem && isPlaying) "Pause" else "Play",
            onClick = onPlayClick,
            emphasized = true,
        )
        OverlayActionChip(
            label = "Stop",
            onClick = onStopClick,
            enabled = showStop,
            emphasized = false,
        )
    }
}

@Composable
private fun OverlayActionChip(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    emphasized: Boolean,
) {
    Surface(
        modifier = Modifier.clickable(
            enabled = enabled,
            onClick = onClick,
        ),
        shape = RoundedCornerShape(999.dp),
        color = if (emphasized) {
            Color(0xFFE62117).copy(alpha = if (enabled) 0.92f else 0.4f)
        } else {
            Color.Black.copy(alpha = if (enabled) 0.68f else 0.3f)
        },
        contentColor = Color.White,
        tonalElevation = 3.dp,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = if (enabled) 1f else 0.65f),
        )
    }
}

private fun shareDownloadedFile(
    context: android.content.Context,
    item: DownloadedMediaItem,
) {
    val file = File(item.filePath)
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file,
    )
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = item.mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share file"))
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

private fun Long.toDurationLabel(): String {
    if (this <= 0L) return "0:00"
    val totalSeconds = this / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}
