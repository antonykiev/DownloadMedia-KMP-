package com.media.downloader.feature.pasteurl.domain.usecase

import android.app.Application
import android.os.Environment
import com.media.downloader.feature.pasteurl.domain.model.DownloadableFormat
import com.media.downloader.feature.pasteurl.domain.model.SavedDownloadArtifact
import com.media.downloader.feature.pasteurl.domain.model.VideoPreview
import com.media.downloader.feature.pasteurl.domain.service.YouTubeInspectionService
import dev.zacsweers.metro.Inject
import java.io.File

@Inject
actual class SavePreparedDownloadUseCase(
    private val application: Application,
    private val inspectionService: YouTubeInspectionService,
) {
    actual suspend operator fun invoke(
        preview: VideoPreview,
        format: DownloadableFormat,
        sourceUrl: String,
        onProgress: suspend (progress: Float, label: String) -> Unit,
    ): SavedDownloadArtifact {
        val outputDir = application.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(application.filesDir, "downloads")
        return inspectionService.savePreparedDownload(
            preview = preview,
            format = format,
            outputDir = outputDir.absolutePath,
            sourceUrl = sourceUrl,
            onProgress = onProgress,
        )
    }
}
