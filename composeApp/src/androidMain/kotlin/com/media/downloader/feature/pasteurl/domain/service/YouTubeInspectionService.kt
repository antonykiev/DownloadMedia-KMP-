package com.media.downloader.feature.pasteurl.domain.service

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.media.downloader.feature.pasteurl.domain.model.DownloadFormatType
import com.media.downloader.feature.pasteurl.domain.model.DownloadInspection
import com.media.downloader.feature.pasteurl.domain.model.DownloadableFormat
import com.media.downloader.feature.pasteurl.domain.model.SavedDownloadArtifact
import com.media.downloader.feature.pasteurl.domain.model.VideoPreview
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.VideoStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

@Inject
actual class YouTubeInspectionService(
    private val downloader: AndroidNewPipeDownloader,
) {
    actual suspend fun inspect(
        normalizedUrl: String,
        videoId: String,
    ): DownloadInspection = withContext(Dispatchers.IO) {
        ensureExtractorInitialized()
        val streamInfo = StreamInfo.getInfo(normalizedUrl)

        val preview = VideoPreview(
            videoId = videoId,
            title = streamInfo.name.ifBlank { "YouTube video $videoId" },
            author = streamInfo.uploaderName.ifBlank { "YouTube" },
            thumbnailUrl = streamInfo.thumbnails.lastOrNull()?.url ?: defaultThumbnailUrl(videoId),
            durationLabel = streamInfo.duration.toDurationLabel(),
        )

        val formats = buildList {
            addAll(streamInfo.videoStreams.orEmpty().mapNotNull(::videoFormat))
            addAll(streamInfo.videoOnlyStreams.orEmpty().mapNotNull(::videoOnlyFormat))
            addAll(streamInfo.audioStreams.orEmpty().mapNotNull(::audioFormat))
        }.distinctBy { it.id }

        require(formats.isNotEmpty()) {
            "No downloadable streams available for this video."
        }

        DownloadInspection(
            sourceUrl = normalizedUrl,
            preview = preview,
            formats = formats,
        )
    }

    actual suspend fun savePreparedDownload(
        preview: VideoPreview,
        format: DownloadableFormat,
        outputDir: String,
        sourceUrl: String,
        onProgress: suspend (progress: Float, label: String) -> Unit,
    ): SavedDownloadArtifact = withContext(Dispatchers.IO) {
        val outputDirFile = File(outputDir)
        outputDirFile.mkdirs()
        ensureExtractorInitialized()

        val baseName = sanitizeFileName(
            "${preview.title}-${format.type.name.lowercase(Locale.US)}-${format.qualityLabel}",
        )
        val mediaFile = uniqueFile(outputDirFile, "$baseName.${format.fileExtension}")
        val tempFile = File(mediaFile.absolutePath + ".part")
        val thumbnailFile = downloadThumbnailIfPossible(
            thumbnailUrl = preview.thumbnailUrl,
            outputDir = outputDirFile,
            baseName = mediaFile.nameWithoutExtension,
        )

        onProgress(0.06f, "Connecting to media stream")
        downloadToFile(
            downloadUrl = format.downloadUrl,
            destination = tempFile,
            progressPrefix = when (format.type) {
                DownloadFormatType.Audio -> "Downloading audio"
                DownloadFormatType.Video -> "Downloading video"
            },
            onProgress = onProgress,
        )

        if (!tempFile.renameTo(mediaFile)) {
            tempFile.copyTo(mediaFile, overwrite = true)
            tempFile.delete()
        }

        SavedDownloadArtifact(
            fileName = mediaFile.name,
            absolutePath = mediaFile.absolutePath,
            thumbnailPath = thumbnailFile?.absolutePath,
            savedAtEpochMillis = System.currentTimeMillis(),
        )
    }

    private fun videoFormat(stream: VideoStream): DownloadableFormat? {
        if (!stream.isUrl) return null
        val extension = extensionFor(formatName = stream.format?.name, type = DownloadFormatType.Video)
        val resolutionLabel = stream.getResolution()
        return DownloadableFormat(
            id = streamId(
                type = DownloadFormatType.Video,
                quality = resolutionLabel,
                container = extension,
                codec = stream.codec,
                url = stream.content,
            ),
            type = DownloadFormatType.Video,
            qualityLabel = resolutionLabel,
            detailLabel = buildString {
                append("Video + audio")
                if (stream.codec.isNotBlank()) {
                    append(" • ")
                    append(stream.codec)
                }
                if (stream.fps > 0) {
                    append(" • ")
                    append(stream.fps)
                    append(" fps")
                }
            },
            containerLabel = extension.uppercase(Locale.US),
            estimatedSizeLabel = "Exact size shown during download",
            recommended = resolutionLabel == "720p" || resolutionLabel == "1080p",
            fileExtension = extension,
            mimeType = mimeTypeFor(DownloadFormatType.Video, extension),
            downloadUrl = stream.content,
        )
    }

    private fun videoOnlyFormat(stream: VideoStream): DownloadableFormat? {
        if (!stream.isUrl) return null
        val extension = extensionFor(formatName = stream.format?.name, type = DownloadFormatType.Video)
        val resolutionLabel = stream.getResolution()
        return DownloadableFormat(
            id = streamId(
                type = DownloadFormatType.Video,
                quality = resolutionLabel,
                container = extension,
                codec = stream.codec,
                url = stream.content,
            ),
            type = DownloadFormatType.Video,
            qualityLabel = resolutionLabel,
            detailLabel = buildString {
                append("Video only")
                if (stream.codec.isNotBlank()) {
                    append(" • ")
                    append(stream.codec)
                }
                if (stream.fps > 0) {
                    append(" • ")
                    append(stream.fps)
                    append(" fps")
                }
            },
            containerLabel = extension.uppercase(Locale.US),
            estimatedSizeLabel = "Exact size shown during download",
            recommended = false,
            fileExtension = extension,
            mimeType = mimeTypeFor(DownloadFormatType.Video, extension),
            downloadUrl = stream.content,
        )
    }

    private fun audioFormat(stream: AudioStream): DownloadableFormat? {
        if (!stream.isUrl) return null
        val extension = extensionFor(formatName = stream.format?.name, type = DownloadFormatType.Audio)
        val bitrate = stream.averageBitrate.takeIf { it > 0 } ?: stream.bitrate
        return DownloadableFormat(
            id = streamId(
                type = DownloadFormatType.Audio,
                quality = stream.quality,
                container = extension,
                codec = stream.codec,
                url = stream.content,
            ),
            type = DownloadFormatType.Audio,
            qualityLabel = if (bitrate > 0) {
                "$bitrate kbps"
            } else {
                stream.quality.ifBlank { "Audio" }
            },
            detailLabel = buildString {
                append("Audio only")
                if (stream.codec.isNotBlank()) {
                    append(" • ")
                    append(stream.codec)
                }
            },
            containerLabel = extension.uppercase(Locale.US),
            estimatedSizeLabel = "Exact size shown during download",
            recommended = extension == "m4a" || extension == "mp3",
            fileExtension = extension,
            mimeType = mimeTypeFor(DownloadFormatType.Audio, extension),
            downloadUrl = stream.content,
        )
    }

    private suspend fun downloadToFile(
        downloadUrl: String,
        destination: File,
        progressPrefix: String,
        onProgress: suspend (progress: Float, label: String) -> Unit,
    ) {
        val connection = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept-Encoding", "identity")
        }

        val totalBytes = connection.contentLengthLong.takeIf { it > 0L }
        val input = connection.inputStream
        destination.outputStream().buffered().use { output ->
            input.buffered().use { stream ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var downloadedBytes = 0L
                while (true) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    downloadedBytes += read

                    val progress = if (totalBytes != null) {
                        ((downloadedBytes.toDouble() / totalBytes.toDouble()) * 0.92 + 0.08)
                            .toFloat()
                            .coerceIn(0f, 0.99f)
                    } else {
                        0.08f
                    }
                    val progressLabel = if (totalBytes != null) {
                        "$progressPrefix ${downloadedBytes.toSizeLabel()} / ${totalBytes.toSizeLabel()}"
                    } else {
                        "$progressPrefix ${downloadedBytes.toSizeLabel()}"
                    }
                    onProgress(progress, progressLabel)
                }
            }
        }
        connection.disconnect()
        onProgress(1f, "Saved ${destination.name.removeSuffix(".part")}")
    }

    private fun downloadThumbnailIfPossible(
        thumbnailUrl: String,
        outputDir: File,
        baseName: String,
    ): File? {
        return runCatching {
            val connection = (URL(thumbnailUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", USER_AGENT)
            }
            val bitmap = connection.inputStream.use(BitmapFactory::decodeStream) ?: return@runCatching null
            val file = uniqueFile(outputDir, "$baseName.jpg")
            FileOutputStream(file).use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, output)
            }
            connection.disconnect()
            file
        }.getOrNull()
    }

    private fun extensionFor(
        formatName: String?,
        type: DownloadFormatType,
    ): String {
        val normalized = formatName?.lowercase(Locale.US).orEmpty()
        return when (normalized) {
            "mpeg_4", "mp4" -> if (type == DownloadFormatType.Audio) "m4a" else "mp4"
            "webm" -> if (type == DownloadFormatType.Audio) "webma" else "webm"
            "v3gpp", "3gpp" -> "3gp"
            else -> if (type == DownloadFormatType.Audio) "m4a" else "mp4"
        }
    }

    private fun mimeTypeFor(
        type: DownloadFormatType,
        extension: String,
    ): String {
        return when (extension) {
            "mp4" -> "video/mp4"
            "m4v" -> "video/mp4"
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
            else -> if (type == DownloadFormatType.Audio) "audio/*" else "video/*"
        }
    }

    private fun Long.toDurationLabel(): String {
        if (this <= 0L) return "Duration unavailable"
        val totalSeconds = this
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%d:%02d".format(minutes, seconds)
        }
    }

    private fun Long.toSizeLabel(): String {
        val kilobytes = this / 1024.0
        if (kilobytes < 1024) return "${kilobytes.roundToInt()} KB"
        val megabytes = kilobytes / 1024.0
        if (megabytes < 1024) return String.format(Locale.US, "%.1f MB", megabytes)
        val gigabytes = megabytes / 1024.0
        return String.format(Locale.US, "%.2f GB", gigabytes)
    }

    private fun streamId(
        type: DownloadFormatType,
        quality: String,
        container: String,
        codec: String,
        url: String,
    ): String {
        val suffix = url.hashCode().toUInt().toString(16)
        return buildString {
            append(type.name.lowercase(Locale.US))
            append('-')
            append(sanitizeFileName(quality.ifBlank { "stream" }))
            append('-')
            append(container)
            if (codec.isNotBlank()) {
                append('-')
                append(sanitizeFileName(codec))
            }
            append('-')
            append(suffix)
        }
    }

    private fun uniqueFile(
        outputDir: File,
        fileName: String,
    ): File {
        val dotIndex = fileName.lastIndexOf('.')
        val name = if (dotIndex >= 0) fileName.substring(0, dotIndex) else fileName
        val extension = if (dotIndex >= 0) fileName.substring(dotIndex) else ""
        var candidate = File(outputDir, fileName)
        var counter = 1
        while (candidate.exists()) {
            candidate = File(outputDir, "$name-$counter$extension")
            counter += 1
        }
        return candidate
    }

    private fun ensureExtractorInitialized() {
        if (initialized.get()) return
        synchronized(initialized) {
            if (initialized.get()) return
            NewPipe.init(downloader, Localization.fromLocale(Locale.getDefault()))
            initialized.set(true)
        }
    }

    private fun defaultThumbnailUrl(videoId: String): String = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

    private fun sanitizeFileName(input: String): String {
        return input
            .replace(Regex("[^A-Za-z0-9._-]+"), "-")
            .trim('-')
            .ifBlank { "download" }
            .take(90)
    }

    private companion object {
        private val initialized = AtomicBoolean(false)
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; MediaDownloader) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/136.0.0.0 Mobile Safari/537.36"
    }
}
