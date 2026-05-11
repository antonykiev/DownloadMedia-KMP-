package com.media.downloader.feature.pasteurl.domain.usecase

import com.media.downloader.feature.pasteurl.domain.model.DownloadableFormat
import com.media.downloader.feature.pasteurl.domain.model.SavedDownloadArtifact
import com.media.downloader.feature.pasteurl.domain.model.VideoPreview
import com.media.downloader.feature.pasteurl.domain.service.YouTubeInspectionService
import dev.zacsweers.metro.Inject
import platform.Foundation.*

@Inject
actual class SavePreparedDownloadUseCase(
    private val inspectionService: YouTubeInspectionService,
) {
    actual suspend operator fun invoke(
        preview: VideoPreview,
        format: DownloadableFormat,
        sourceUrl: String,
        onProgress: suspend (progress: Float, label: String) -> Unit,
    ): SavedDownloadArtifact {
        val documentsPath = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true).first() as String
        val downloadsPath = "$documentsPath/downloads"
        
        return inspectionService.savePreparedDownload(
            preview = preview,
            format = format,
            outputDir = downloadsPath,
            sourceUrl = sourceUrl,
            onProgress = onProgress,
        )
    }
}
