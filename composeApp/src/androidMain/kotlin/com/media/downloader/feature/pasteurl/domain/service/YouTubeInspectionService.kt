package com.media.downloader.feature.pasteurl.domain.service

import android.graphics.BitmapFactory
import com.media.downloader.feature.pasteurl.domain.model.DownloadFormatType
import com.media.downloader.feature.pasteurl.domain.model.DownloadInspection
import com.media.downloader.feature.pasteurl.domain.model.DownloadableFormat
import com.media.downloader.feature.pasteurl.domain.model.SavedDownloadArtifact
import com.media.downloader.feature.pasteurl.domain.model.VideoPreview
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

@Inject
class YouTubeInspectionService {
    suspend fun inspect(
        normalizedUrl: String,
        videoId: String,
    ): DownloadInspection = withContext(Dispatchers.IO) {
        val metadata = fetchOEmbed(normalizedUrl).getOrNull()
        val preview = VideoPreview(
            videoId = videoId,
            title = metadata?.title ?: "YouTube video $videoId",
            author = metadata?.author ?: "YouTube",
            thumbnailUrl = metadata?.thumbnailUrl ?: defaultThumbnailUrl(videoId),
            durationLabel = metadata?.durationLabel ?: "Ready for format selection",
        )
        DownloadInspection(
            sourceUrl = normalizedUrl,
            preview = preview,
            formats = defaultFormats(),
        )
    }

    private fun fetchOEmbed(normalizedUrl: String): Result<RemotePreviewMetadata> {
        return runCatching {
            val requestUrl = URL(
                "https://www.youtube.com/oembed?url=${normalizedUrl.encodeForQuery()}&format=json",
            )
            val connection = (requestUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6_000
                readTimeout = 6_000
                setRequestProperty("User-Agent", "MediaDownloader/1.0")
            }
            connection.inputStream.bufferedReader().use { reader ->
                val json = JSONObject(reader.readText())
                RemotePreviewMetadata(
                    title = json.optString("title").ifBlank { "YouTube preview" },
                    author = json.optString("author_name").ifBlank { "YouTube" },
                    thumbnailUrl = json.optString("thumbnail_url").ifBlank { null },
                    durationLabel = "Preview loaded",
                )
            }.also {
                connection.disconnect()
            }
        }
    }

    suspend fun savePreparedDownload(
        preview: VideoPreview,
        format: DownloadableFormat,
        outputDir: File,
        sourceUrl: String,
    ): SavedDownloadArtifact = withContext(Dispatchers.IO) {
        outputDir.mkdirs()
        val baseName = sanitizeFileName("${preview.title}-${format.type.name.lowercase()}-${format.qualityLabel}")
        val metadataFile = File(outputDir, "$baseName.json")
        metadataFile.writeText(
            """
            {
              "title": ${preview.title.asJson()},
              "author": ${preview.author.asJson()},
              "videoId": ${preview.videoId.asJson()},
              "sourceUrl": ${sourceUrl.asJson()},
              "selectedFormat": {
                "id": ${format.id.asJson()},
                "type": ${format.type.name.asJson()},
                "quality": ${format.qualityLabel.asJson()},
                "details": ${format.detailLabel.asJson()},
                "container": ${format.containerLabel.asJson()},
                "estimatedSize": ${format.estimatedSizeLabel.asJson()}
              },
              "note": "This stage saves the analyzed download package locally. The media transfer engine can be swapped in later without changing the UI flow."
            }
            """.trimIndent(),
        )

        val thumbnailFile = runCatching {
            val file = File(outputDir, "$baseName.jpg")
            URL(preview.thumbnailUrl).openStream().use { input ->
                BitmapFactory.decodeStream(input)?.let { bitmap ->
                    file.outputStream().use { output ->
                        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, output)
                    }
                    file
                }
            }
        }.getOrNull()

        SavedDownloadArtifact(
            fileName = metadataFile.name,
            absolutePath = metadataFile.absolutePath,
            thumbnailPath = thumbnailFile?.absolutePath,
            savedAtEpochMillis = System.currentTimeMillis(),
        )
    }

    private fun defaultFormats(): List<DownloadableFormat> {
        return listOf(
            DownloadableFormat(
                id = "video-1080-mp4",
                type = DownloadFormatType.Video,
                qualityLabel = "1080p",
                detailLabel = "H.264 progressive stream",
                containerLabel = "MP4",
                estimatedSizeLabel = "~160 MB",
                recommended = true,
                fileExtension = "mp4",
            ),
            DownloadableFormat(
                id = "video-720-mp4",
                type = DownloadFormatType.Video,
                qualityLabel = "720p",
                detailLabel = "Balanced quality and transfer size",
                containerLabel = "MP4",
                estimatedSizeLabel = "~95 MB",
                recommended = false,
                fileExtension = "mp4",
            ),
            DownloadableFormat(
                id = "video-480-webm",
                type = DownloadFormatType.Video,
                qualityLabel = "480p",
                detailLabel = "Smaller file for quick offline viewing",
                containerLabel = "WEBM",
                estimatedSizeLabel = "~55 MB",
                recommended = false,
                fileExtension = "webm",
            ),
            DownloadableFormat(
                id = "audio-320-mp3",
                type = DownloadFormatType.Audio,
                qualityLabel = "320 kbps",
                detailLabel = "High bitrate audio-only extraction",
                containerLabel = "MP3",
                estimatedSizeLabel = "~11 MB",
                recommended = true,
                fileExtension = "mp3",
            ),
            DownloadableFormat(
                id = "audio-128-m4a",
                type = DownloadFormatType.Audio,
                qualityLabel = "128 kbps",
                detailLabel = "Compact audio for faster save",
                containerLabel = "M4A",
                estimatedSizeLabel = "~5 MB",
                recommended = false,
                fileExtension = "m4a",
            ),
        )
    }

    private fun defaultThumbnailUrl(videoId: String): String = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

    private fun String.encodeForQuery(): String = java.net.URLEncoder.encode(this, Charsets.UTF_8.name())

    private fun sanitizeFileName(input: String): String {
        return input
            .replace(Regex("[^A-Za-z0-9._-]+"), "-")
            .trim('-')
            .ifBlank { "prepared-download" }
            .take(72)
    }

    private fun String.asJson(): String {
        return JSONObject.quote(this)
    }
}

private data class RemotePreviewMetadata(
    val title: String,
    val author: String,
    val thumbnailUrl: String?,
    val durationLabel: String,
)
