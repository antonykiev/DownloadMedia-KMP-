package com.media.downloader.feature.history.domain.model

import com.media.downloader.feature.pasteurl.domain.model.DownloadFormatType

data class DownloadedMediaItem(
    val filePath: String,
    val displayName: String,
    val previewImagePath: String?,
    val mimeType: String,
    val formatType: DownloadFormatType,
    val durationMs: Long,
    val lastPositionMs: Long = 0L,
    val savedAtEpochMillis: Long,
) {
    val isVideo: Boolean
        get() = formatType == DownloadFormatType.Video

    val isAudio: Boolean
        get() = formatType == DownloadFormatType.Audio
}
