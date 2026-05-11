package com.media.downloader.feature.pasteurl.domain.model

data class VideoPreview(
    val videoId: String,
    val title: String,
    val author: String,
    val thumbnailUrl: String,
    val durationLabel: String,
)
