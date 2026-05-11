package com.media.downloader.feature.pasteurl.domain.service

import com.media.downloader.feature.pasteurl.domain.model.DownloadInspection
import com.media.downloader.feature.pasteurl.domain.model.DownloadableFormat
import com.media.downloader.feature.pasteurl.domain.model.SavedDownloadArtifact
import com.media.downloader.feature.pasteurl.domain.model.VideoPreview

expect class YouTubeInspectionService {
    suspend fun inspect(
        normalizedUrl: String,
        videoId: String,
    ): DownloadInspection

    suspend fun savePreparedDownload(
        preview: VideoPreview,
        format: DownloadableFormat,
        outputDir: String,
        sourceUrl: String,
        onProgress: suspend (progress: Float, label: String) -> Unit,
    ): SavedDownloadArtifact
}
