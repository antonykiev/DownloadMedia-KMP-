package com.media.downloader.feature.pasteurl.presentation

import android.graphics.BitmapFactory
import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.media.downloader.app.ui.MediaDownloaderTheme
import com.media.downloader.feature.pasteurl.domain.model.DownloadFormatType
import com.media.downloader.feature.pasteurl.domain.model.DownloadInspection
import com.media.downloader.feature.pasteurl.domain.model.DownloadableFormat
import com.media.downloader.feature.pasteurl.domain.model.RecentUrl
import com.media.downloader.feature.pasteurl.domain.model.SavedDownloadArtifact
import com.media.downloader.feature.pasteurl.domain.model.VideoPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

@Composable
fun PasteUrlRoute(
    viewModel: PasteUrlViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsState()
    PasteUrlScreen(
        modifier = modifier,
        state = state,
        onAction = viewModel::onAction,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PasteUrlScreen(
    modifier: Modifier = Modifier,
    state: PasteUrlUiState,
    onAction: (PasteUrlAction) -> Unit,
) {
    val clipboardManager = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        val message = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = message,
            duration = SnackbarDuration.Short,
        )
        onAction(PasteUrlAction.StatusDismissed)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = Color.Transparent,
    ) { innerPadding ->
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    top = innerPadding.calculateTopPadding() + 12.dp,
                    end = 20.dp,
                    bottom = innerPadding.calculateBottomPadding() + 28.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item {
                    HeaderCard()
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        tonalElevation = 2.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Text(
                                text = "Paste URL",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Medium,
                            )
                            OutlinedTextField(
                                value = state.urlInput,
                                onValueChange = { onAction(PasteUrlAction.UrlChanged(it)) },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3,
                                singleLine = false,
                                label = { Text("YouTube video or Shorts link") },
                                placeholder = {
                                    Text("https://www.youtube.com/watch?v=...")
                                },
                                supportingText = {
                                    val message = state.validationMessage
                                        ?: "Accepted examples: youtube.com, m.youtube.com, music.youtube.com, youtu.be"
                                    Text(message)
                                },
                                isError = state.validationMessage != null,
                                shape = RoundedCornerShape(22.dp),
                            )
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Button(
                                    onClick = { onAction(PasteUrlAction.InspectClicked) },
                                    enabled = state.canInspect && !state.isInspecting,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    if (state.isInspecting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                    }
                                    Text("Inspect Formats")
                                }
                                TextButton(
                                    onClick = {
                                        val clipboardText = clipboardManager.getText()?.text.orEmpty()
                                        if (clipboardText.isNotBlank()) {
                                            onAction(PasteUrlAction.UrlChanged(clipboardText))
                                        }
                                    },
                                    modifier = Modifier.align(Alignment.End),
                                ) {
                                    Text("Paste Clipboard")
                                }
                            }
                        }
                    }
                }

                state.inspection?.let { inspection ->
                    item {
                        PreviewCard(inspection = inspection)
                    }

                    item {
                        FormatChooser(
                            state = state,
                            onFormatSelected = { onAction(PasteUrlAction.FormatSelected(it)) },
                            onDownloadClicked = { onAction(PasteUrlAction.DownloadClicked) },
                        )
                    }
                }

                if (state.hasPreview) {
                    item {
                        ProgressCard(
                            progress = state.downloadProgress,
                            label = state.downloadProgressLabel,
                            isDownloading = state.isDownloading,
                        )
                    }
                }

                state.savedArtifact?.let { artifact ->
                    item {
                        SavedArtifactCard(savedArtifact = artifact)
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Recent links",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Tap any previous link to refill and inspect again instantly.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (state.recentUrls.isEmpty()) {
                    item {
                        EmptyRecentUrlsCard()
                    }
                } else {
                    items(
                        items = state.recentUrls,
                        key = { it.id },
                    ) { recentUrl ->
                        RecentUrlCard(
                            recentUrl = recentUrl,
                            onClick = {
                                onAction(PasteUrlAction.RecentUrlClicked(recentUrl.normalizedUrl))
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderCard() {
    Surface(
        shape = RoundedCornerShape(30.dp),
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Stage 2",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "Inspect formats, preview the video, and save the package locally.",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "This screen now walks through the whole pre-download flow: URL validation, preview metadata, audio or video quality selection, progress feedback, and a concrete save step on Android.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FeatureChip(label = "Preview")
                FeatureChip(label = "Format picker")
                FeatureChip(label = "Progress")
                FeatureChip(label = "Save to device")
            }
        }
    }
}

@Composable
private fun FeatureChip(label: String) {
    AssistChip(
        onClick = {},
        label = { Text(label) },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
    )
}

@Composable
private fun PreviewCard(inspection: DownloadInspection) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Video preview",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium,
            )
            RemoteThumbnail(
                url = inspection.preview.thumbnailUrl,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
            )
            Text(
                text = inspection.preview.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = inspection.preview.author,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PreviewInfoChip("Video ID ${inspection.preview.videoId}")
                PreviewInfoChip(inspection.preview.durationLabel)
                PreviewInfoChip("${inspection.formats.size} formats staged")
            }
            Text(
                text = inspection.sourceUrl,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PreviewInfoChip(label: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FormatChooser(
    state: PasteUrlUiState,
    onFormatSelected: (String) -> Unit,
    onDownloadClicked: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Choose video or audio quality",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = "Inspect the available streams below, then download the selected media to device.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (state.videoFormats.isNotEmpty()) {
                FormatSectionTitle("Video formats")
                state.videoFormats.forEach { format ->
                    FormatCard(
                        format = format,
                        selected = state.selectedFormatId == format.id,
                        onClick = { onFormatSelected(format.id) },
                    )
                }
            }

            if (state.audioFormats.isNotEmpty()) {
                FormatSectionTitle("Audio formats")
                state.audioFormats.forEach { format ->
                    FormatCard(
                        format = format,
                        selected = state.selectedFormatId == format.id,
                        onClick = { onFormatSelected(format.id) },
                    )
                }
            }

            state.selectedFormat?.let { format ->
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Selected output",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "${format.type.name} ${format.qualityLabel} • ${format.containerLabel}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "${format.detailLabel} • ${format.estimatedSizeLabel}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Button(
                onClick = onDownloadClicked,
                enabled = state.canDownload,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
            ) {
                if (state.isDownloading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Text("Save To Device")
            }
        }
    }
}

@Composable
private fun FormatSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun FormatCard(
    format: DownloadableFormat,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        tonalElevation = if (selected) 4.dp else 1.dp,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
        ),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.surface
        },
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (format.type == DownloadFormatType.Video) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
            ) {
                Text(
                    text = format.containerLabel,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = format.qualityLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (format.recommended) {
                    Text(
                        text = "Recommended",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Text(
                text = format.detailLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = format.estimatedSizeLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProgressCard(
    progress: Float,
    label: String,
    isDownloading: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Download progress",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium,
            )
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (isDownloading) "Downloading media to local storage" else "The latest downloaded file is ready",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun SavedArtifactCard(savedArtifact: SavedDownloadArtifact) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Saved to device",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = savedArtifact.fileName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = savedArtifact.absolutePath,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            savedArtifact.thumbnailPath?.let { thumbnailPath ->
                Text(
                    text = "Preview image: $thumbnailPath",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EmptyRecentUrlsCard() {
    Surface(
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "No recent links yet",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Once you inspect a link, it will be stored locally here for quick reuse.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RecentUrlCard(
    recentUrl: RecentUrl,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = recentUrl.hostLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = DateUtils.getRelativeTimeSpanString(
                        recentUrl.savedAtEpochMillis,
                        System.currentTimeMillis(),
                        DateUtils.MINUTE_IN_MILLIS,
                    ).toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = recentUrl.normalizedUrl,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            Text(
                text = "Tap to reuse and inspect this link",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RemoteThumbnail(
    url: String,
    modifier: Modifier = Modifier,
) {
    val thumbnailBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = url) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                URL(url).openStream().use { input ->
                    BitmapFactory.decodeStream(input)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        if (thumbnailBitmap != null) {
            Image(
                bitmap = thumbnailBitmap!!,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Thumbnail preview",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun PasteUrlScreenPreview() {
    MediaDownloaderTheme {
        PasteUrlScreen(
            state = PasteUrlUiState.DEFAULT.copy(
                urlInput = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                canInspect = true,
                inspection = DownloadInspection(
                    sourceUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                    preview = VideoPreview(
                        videoId = "dQw4w9WgXcQ",
                        title = "Never Gonna Give You Up",
                        author = "Rick Astley",
                        thumbnailUrl = "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
                        durationLabel = "Preview loaded",
                    ),
                    formats = listOf(
                        DownloadableFormat(
                            id = "video-1080-mp4",
                            type = DownloadFormatType.Video,
                            qualityLabel = "1080p",
                            detailLabel = "H.264 progressive stream",
                            containerLabel = "MP4",
                            estimatedSizeLabel = "~160 MB",
                            recommended = true,
                            fileExtension = "mp4",
                            mimeType = "video/mp4",
                            downloadUrl = "https://example.com/video.mp4",
                        ),
                        DownloadableFormat(
                            id = "audio-320-mp3",
                            type = DownloadFormatType.Audio,
                            qualityLabel = "320 kbps",
                            detailLabel = "High bitrate audio-only extraction",
                            containerLabel = "MP3",
                            estimatedSizeLabel = "~11 MB",
                            recommended = false,
                            fileExtension = "mp3",
                            mimeType = "audio/mpeg",
                            downloadUrl = "https://example.com/audio.mp3",
                        ),
                    ),
                ),
                selectedFormatId = "video-1080-mp4",
                downloadProgress = 0.72f,
                downloadProgressLabel = "Downloading video 72.0 MB / 100.0 MB",
                recentUrls = listOf(
                    RecentUrl(
                        id = 1,
                        normalizedUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                        savedAtEpochMillis = System.currentTimeMillis() - 5 * DateUtils.MINUTE_IN_MILLIS,
                    ),
                    RecentUrl(
                        id = 2,
                        normalizedUrl = "https://youtu.be/jNQXAC9IVRw",
                        savedAtEpochMillis = System.currentTimeMillis() - 42 * DateUtils.MINUTE_IN_MILLIS,
                    ),
                ),
                savedArtifact = SavedDownloadArtifact(
                    fileName = "never-gonna-give-you-up-video-1080p.mp4",
                    absolutePath = "/storage/emulated/0/Android/data/com.media.downloader/files/Download/never-gonna-give-you-up-video-1080p.mp4",
                    thumbnailPath = "/storage/emulated/0/Android/data/com.media.downloader/files/Download/never-gonna-give-you-up-video-1080p.jpg",
                    savedAtEpochMillis = System.currentTimeMillis(),
                ),
            ),
            onAction = {},
        )
    }
}
