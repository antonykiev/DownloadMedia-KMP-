package com.media.downloader.feature.history.data.local

import com.media.downloader.feature.history.data.local.DownloadedMediaEntity
import dev.zacsweers.metro.Inject
import platform.Foundation.*
import platform.AVFoundation.*
import platform.CoreMedia.*

@Inject
@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
actual class DownloadedMediaScanner {
    actual suspend fun scan(): List<DownloadedMediaEntity> {
        val fileManager = NSFileManager.defaultManager
        val documentsPath = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true).first() as String
        val downloadsPath = "$documentsPath/downloads"
        
        val urls = fileManager.contentsOfDirectoryAtURL(
            NSURL.fileURLWithPath(downloadsPath),
            null,
            0u,
            null
        ) as? List<NSURL> ?: return emptyList()

        return urls.mapNotNull { url ->
            val path = url.path ?: return@mapNotNull null
            val fileAttributes = fileManager.attributesOfItemAtPath(path, null) ?: return@mapNotNull null
            val isDirectory = fileAttributes[NSFileType] as? String == NSFileTypeDirectory
            if (isDirectory) return@mapNotNull null

            val extension = url.pathExtension?.lowercase() ?: ""
            val formatType = extensionToFormat(extension) ?: return@mapNotNull null
            val mimeType = extensionToMime(extension)
            
            val asset = AVURLAsset(uRL = url, options = null)
            val duration = (CMTimeGetSeconds(asset.duration) * 1000).toLong()
            
            DownloadedMediaEntity(
                filePath = path,
                displayName = url.lastPathComponent ?: "Unknown",
                previewImagePath = null, // TODO: Implement thumbnail extraction for iOS
                mimeType = mimeType,
                formatType = formatType.name,
                durationMs = duration,
                savedAtEpochMillis = (fileAttributes[NSFileModificationDate] as? NSDate)?.timeIntervalSince1970?.toLong()?.times(1000) ?: 0L
            )
        }.sortedByDescending { it.savedAtEpochMillis }
    }
}
