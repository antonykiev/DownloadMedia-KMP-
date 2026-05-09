package com.media.downloader.feature.pasteurl.domain.usecase

import com.media.downloader.feature.pasteurl.domain.model.RecentUrl
import com.media.downloader.feature.pasteurl.domain.repository.RecentUrlRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow

@Inject
class ObserveRecentUrlsUseCase(
    private val repository: RecentUrlRepository,
) {
    operator fun invoke(limit: Int = 8): Flow<List<RecentUrl>> = repository.observeRecentUrls(limit)
}
