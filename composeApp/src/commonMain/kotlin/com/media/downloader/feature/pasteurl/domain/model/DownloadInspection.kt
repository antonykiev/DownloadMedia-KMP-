package com.media.downloader.feature.pasteurl.domain.model

data class DownloadInspection(
    val sourceUrl: String,
    val preview: VideoPreview,
    val formats: List<DownloadableFormat>,
)
