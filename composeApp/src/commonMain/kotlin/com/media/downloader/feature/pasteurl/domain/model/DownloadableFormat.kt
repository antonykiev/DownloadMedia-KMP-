package com.media.downloader.feature.pasteurl.domain.model

enum class DownloadFormatType {
    Video,
    Audio,
}

data class DownloadableFormat(
    val id: String,
    val type: DownloadFormatType,
    val qualityLabel: String,
    val detailLabel: String,
    val containerLabel: String,
    val estimatedSizeLabel: String,
    val recommended: Boolean,
    val fileExtension: String,
    val mimeType: String,
    val downloadUrl: String,
)
