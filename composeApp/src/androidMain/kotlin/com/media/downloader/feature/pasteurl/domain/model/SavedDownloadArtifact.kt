package com.media.downloader.feature.pasteurl.domain.model

data class SavedDownloadArtifact(
    val fileName: String,
    val absolutePath: String,
    val thumbnailPath: String?,
    val savedAtEpochMillis: Long,
)
