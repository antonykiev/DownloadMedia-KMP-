package com.media.downloader.feature.pasteurl.data.local

import com.media.downloader.feature.pasteurl.domain.model.RecentUrl
import com.media.downloader.feature.pasteurl.domain.repository.RecentUrlRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Inject
class RoomRecentUrlRepository(
    private val database: MediaDownloaderDatabase,
) : RecentUrlRepository {

    override fun observeRecentUrls(limit: Int): Flow<List<RecentUrl>> {
        return database.recentUrlDao()
            .observeRecentUrls(limit)
            .map { entities ->
                entities.map { entity ->
                    RecentUrl(
                        id = entity.id,
                        normalizedUrl = entity.normalizedUrl,
                        savedAtEpochMillis = entity.savedAtEpochMillis,
                    )
                }
            }
    }

    override suspend fun saveRecentUrl(normalizedUrl: String) {
        val dao = database.recentUrlDao()
        dao.deleteByNormalizedUrl(normalizedUrl)
        dao.insert(
            RecentUrlEntity(
                normalizedUrl = normalizedUrl,
                savedAtEpochMillis = kotlinx.datetime.Clock.System.now().toEpochMilliseconds(),
            ),
        )
        dao.trimToLatest(keepCount = 8)
    }
}
