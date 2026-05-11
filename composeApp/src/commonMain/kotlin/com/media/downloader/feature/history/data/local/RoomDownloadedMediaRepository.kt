package com.media.downloader.feature.history.data.local

import com.media.downloader.feature.history.domain.model.DownloadedMediaItem
import com.media.downloader.feature.history.domain.repository.DownloadedMediaRepository
import com.media.downloader.feature.pasteurl.domain.model.DownloadFormatType
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Inject
class RoomDownloadedMediaRepository(
    private val database: com.media.downloader.feature.pasteurl.data.local.MediaDownloaderDatabase,
    private val scanner: DownloadedMediaScanner,
) : DownloadedMediaRepository {

    override fun observeDownloadedMedia(): Flow<List<DownloadedMediaItem>> {
        return database.downloadedMediaDao()
            .observeDownloadedMedia()
            .map { entities ->
                entities.map { entity ->
                    DownloadedMediaItem(
                        filePath = entity.filePath,
                        displayName = entity.displayName,
                        previewImagePath = entity.previewImagePath,
                        mimeType = entity.mimeType,
                        formatType = DownloadFormatType.valueOf(entity.formatType),
                        durationMs = entity.durationMs,
                        lastPositionMs = entity.lastPositionMs,
                        savedAtEpochMillis = entity.savedAtEpochMillis,
                    )
                }
            }
    }

    override suspend fun updateLastPosition(filePath: String, positionMs: Long) {
        database.downloadedMediaDao().updateLastPosition(filePath, positionMs)
    }

    override suspend fun refreshDownloadedMedia() {
        val items = scanner.scan()
        val dao = database.downloadedMediaDao()
        dao.clearAll()
        if (items.isNotEmpty()) {
            dao.insertAll(items)
        }
    }
}
