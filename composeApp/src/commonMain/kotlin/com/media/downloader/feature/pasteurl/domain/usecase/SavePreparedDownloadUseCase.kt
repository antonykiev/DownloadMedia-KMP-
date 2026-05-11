package com.media.downloader.feature.pasteurl.domain.usecase

import com.media.downloader.feature.pasteurl.domain.model.DownloadableFormat
import com.media.downloader.feature.pasteurl.domain.model.SavedDownloadArtifact
import com.media.downloader.feature.pasteurl.domain.model.VideoPreview
import com.media.downloader.feature.pasteurl.domain.service.YouTubeInspectionService
import dev.zacsweers.metro.Inject

expect class SavePreparedDownloadUseCase {
    suspend operator fun invoke(
        preview: VideoPreview,
        format: DownloadableFormat,
        sourceUrl: String,
        onProgress: suspend (progress: Float, label: String) -> Unit,
    ): SavedDownloadArtifact
}
