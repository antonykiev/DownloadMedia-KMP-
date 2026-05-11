package com.media.downloader.feature.pasteurl.domain.usecase

import com.media.downloader.feature.pasteurl.domain.repository.RecentUrlRepository
import dev.zacsweers.metro.Inject

@Inject
class SaveRecentUrlUseCase(
    private val repository: RecentUrlRepository,
) {
    suspend operator fun invoke(normalizedUrl: String) {
        repository.saveRecentUrl(normalizedUrl)
    }
}
