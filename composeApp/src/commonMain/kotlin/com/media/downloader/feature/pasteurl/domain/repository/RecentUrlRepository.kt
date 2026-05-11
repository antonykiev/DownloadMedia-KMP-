package com.media.downloader.feature.pasteurl.domain.repository

import com.media.downloader.feature.pasteurl.domain.model.RecentUrl
import kotlinx.coroutines.flow.Flow

interface RecentUrlRepository {
    fun observeRecentUrls(limit: Int = 8): Flow<List<RecentUrl>>

    suspend fun saveRecentUrl(normalizedUrl: String)
}
