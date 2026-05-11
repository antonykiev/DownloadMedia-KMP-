package com.media.downloader.feature.history.domain.repository

import com.media.downloader.feature.history.domain.model.DownloadedMediaItem
import kotlinx.coroutines.flow.Flow

interface DownloadedMediaRepository {
    fun observeDownloadedMedia(): Flow<List<DownloadedMediaItem>>

    suspend fun refreshDownloadedMedia()

    suspend fun updateLastPosition(filePath: String, positionMs: Long)
}
