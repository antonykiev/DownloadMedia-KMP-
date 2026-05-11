package com.media.downloader.feature.history.data.local

import com.media.downloader.feature.pasteurl.domain.model.DownloadFormatType

expect class DownloadedMediaScanner {
    suspend fun scan(): List<DownloadedMediaEntity>
}

fun extensionToFormat(extension: String): DownloadFormatType? {
    return when (extension) {
        "mp4", "webm", "mkv", "mov", "3gp", "m4v" -> DownloadFormatType.Video
        "mp3", "m4a", "wav", "ogg", "opus", "flac", "aac", "webma" -> DownloadFormatType.Audio
        else -> null
    }
}

fun extensionToMime(extension: String): String {
    return when (extension) {
        "mp4", "m4v" -> "video/mp4"
        "webm" -> "video/webm"
        "mkv" -> "video/x-matroska"
        "mov" -> "video/quicktime"
        "3gp" -> "video/3gpp"
        "mp3" -> "audio/mpeg"
        "m4a", "aac" -> "audio/mp4"
        "wav" -> "audio/wav"
        "ogg" -> "audio/ogg"
        "opus" -> "audio/opus"
        "flac" -> "audio/flac"
        "webma" -> "audio/webm"
        else -> "application/octet-stream"
    }
}
