package com.media.downloader.feature.pasteurl.domain.service

import com.media.downloader.feature.pasteurl.domain.model.DownloadFormatType
import com.media.downloader.feature.pasteurl.domain.model.DownloadInspection
import com.media.downloader.feature.pasteurl.domain.model.DownloadableFormat
import com.media.downloader.feature.pasteurl.domain.model.SavedDownloadArtifact
import com.media.downloader.feature.pasteurl.domain.model.VideoPreview
import dev.zacsweers.metro.Inject
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.Foundation.*
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.posix.memcpy

@Inject
actual class YouTubeInspectionService {

    actual suspend fun inspect(
        normalizedUrl: String,
        videoId: String,
    ): DownloadInspection {
        // Since NewPipe is Java-only, we'd ideally use a Kotlin-multiplatform extraction library 
        // or a remote API. For now, as we're migrating to iOS, we'll provide a placeholder 
        // that suggests how it would be implemented if we had a native/shared extractor.
        // In a real-world scenario, you might use a wrapper around a Python-based extractor (like yt-dlp) 
        // or a custom KMP implementation.
        
        throw UnsupportedOperationException("YouTube extraction on iOS is not yet implemented using a native extractor. Consider using a shared API service.")
    }

    actual suspend fun savePreparedDownload(
        preview: VideoPreview,
        format: DownloadableFormat,
        outputDir: String,
        sourceUrl: String,
        onProgress: suspend (progress: Float, label: String) -> Unit,
    ): SavedDownloadArtifact = withContext(Dispatchers.IO) {
        val fileManager = NSFileManager.defaultManager
        if (!fileManager.fileExistsAtPath(outputDir)) {
            fileManager.createDirectoryAtPath(outputDir, withIntermediateDirectories = true, attributes = null, error = null)
        }

        val baseName = sanitizeFileName("${preview.title}-${format.type.name.lowercase()}-${format.qualityLabel}")
        val mediaFileName = "$baseName.${format.fileExtension}"
        val mediaPath = "$outputDir/$mediaFileName"
        
        // Ensure unique file name
        var finalPath = mediaPath
        var counter = 1
        while (fileManager.fileExistsAtPath(finalPath)) {
            finalPath = "$outputDir/$baseName-$counter.${format.fileExtension}"
            counter++
        }

        val url = NSURL.URLWithString(format.downloadUrl) ?: throw IllegalArgumentException("Invalid download URL")
        
        onProgress(0.05f, "Connecting to media stream")
        
        val data = NSData.dataWithContentsOfURL(url) ?: throw IllegalStateException("Failed to download media")
        
        onProgress(0.9f, "Saving to file")
        data.writeToFile(finalPath, true)

        val thumbnailPath = saveThumbnailIfPossible(preview.thumbnailUrl, outputDir, NSUUID().UUIDString)

        SavedDownloadArtifact(
            fileName = finalPath.split("/").last(),
            absolutePath = finalPath,
            thumbnailPath = thumbnailPath,
            savedAtEpochMillis = (NSDate().timeIntervalSince1970 * 1000).toLong()
        )
    }

    private fun saveThumbnailIfPossible(url: String, outputDir: String, baseName: String): String? {
        val nsUrl = NSURL.URLWithString(url) ?: return null
        val data = NSData.dataWithContentsOfURL(nsUrl) ?: return null
        val image = UIImage.imageWithData(data) ?: return null
        val jpegData = UIImageJPEGRepresentation(image, 0.9) ?: return null
        val path = "$outputDir/$baseName.jpg"
        jpegData.writeToFile(path, true)
        return path
    }

    private fun sanitizeFileName(input: String): String {
        return input.replace(Regex("[^A-Za-z0-9._-]+"), "-")
            .trim('-')
            .ifBlank { "download" }
            .take(90)
    }
}
