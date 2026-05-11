package com.media.downloader.feature.history.data.local

import android.app.Application
import android.media.MediaMetadataRetriever
import android.os.Environment
import com.media.downloader.feature.pasteurl.domain.model.DownloadFormatType
import dev.zacsweers.metro.Inject
import java.io.File
import java.util.Locale

@Inject
actual class DownloadedMediaScanner(
    private val application: Application,
) {
    actual suspend fun scan(): List<DownloadedMediaEntity> {
        val downloadsDir = application.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(application.filesDir, "downloads")
        if (!downloadsDir.exists()) {
            return emptyList()
        }

        return downloadsDir.listFiles()
            .orEmpty()
            .filter { file -> file.isFile }
            .mapNotNull(::toMediaEntity)
            .sortedByDescending { it.savedAtEpochMillis }
    }

    private fun toMediaEntity(file: File): DownloadedMediaEntity? {
        val extension = file.extension.lowercase(Locale.US)
        val formatType = extensionToFormat(extension) ?: return null
        val mimeType = extensionToMime(extension)
        val displayName = extractTitle(file) ?: file.nameWithoutExtension.replace('-', ' ')
        val durationMs = extractDuration(file)
        return DownloadedMediaEntity(
            filePath = file.absolutePath,
            displayName = displayName,
            previewImagePath = findPreviewImage(file)?.absolutePath,
            mimeType = mimeType,
            formatType = formatType.name,
            durationMs = durationMs,
            savedAtEpochMillis = file.lastModified(),
        )
    }

    private fun extractTitle(file: File): String? {
        val retriever = MediaMetadataRetriever()
        return runCatching {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }
        }.getOrNull().also {
            runCatching { retriever.release() }
        }
    }

    private fun extractDuration(file: File): Long {
        val retriever = MediaMetadataRetriever()
        return runCatching {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?: 0L
        }.getOrDefault(0L).also {
            runCatching { retriever.release() }
        }
    }

    private fun extensionToFormat(extension: String): DownloadFormatType? {
        return when (extension) {
            "mp4", "webm", "mkv", "mov", "3gp", "m4v" -> DownloadFormatType.Video
            "mp3", "m4a", "wav", "ogg", "opus", "flac", "aac", "webma" -> DownloadFormatType.Audio
            else -> null
        }
    }

    private fun extensionToMime(extension: String): String {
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

    private fun findPreviewImage(mediaFile: File): File? {
        val parent = mediaFile.parentFile ?: return null
        val baseName = mediaFile.nameWithoutExtension
        return previewExtensions
            .asSequence()
            .map { extension -> File(parent, "$baseName.$extension") }
            .firstOrNull { candidate -> candidate.exists() && candidate.isFile }
    }

    private companion object {
        private val previewExtensions = listOf("jpg", "jpeg", "png", "webp")
    }
}
