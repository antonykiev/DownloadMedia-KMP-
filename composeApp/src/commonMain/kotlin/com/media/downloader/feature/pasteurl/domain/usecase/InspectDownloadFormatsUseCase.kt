package com.media.downloader.feature.pasteurl.domain.usecase

import com.media.downloader.feature.pasteurl.domain.model.DownloadInspection
import com.media.downloader.feature.pasteurl.domain.service.YouTubeInspectionService
import dev.zacsweers.metro.Inject

@Inject
class InspectDownloadFormatsUseCase(
    private val inspectionService: YouTubeInspectionService,
) {
    suspend operator fun invoke(
        normalizedUrl: String,
        videoId: String,
    ): DownloadInspection {
        return inspectionService.inspect(
            normalizedUrl = normalizedUrl,
            videoId = videoId,
        )
    }
}
