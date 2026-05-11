package com.media.downloader.feature.history.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "downloaded_media")
data class DownloadedMediaEntity(
    @PrimaryKey
    val filePath: String,
    val displayName: String,
    val previewImagePath: String?,
    val mimeType: String,
    val formatType: String,
    val durationMs: Long,
    val lastPositionMs: Long = 0L,
    val savedAtEpochMillis: Long,
)
