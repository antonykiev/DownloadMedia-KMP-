package com.media.downloader.feature.history.presentation

import com.media.downloader.feature.history.domain.model.DownloadedMediaItem

data class DownloadHistoryUiState(
    val isRefreshing: Boolean = false,
    val items: List<DownloadedMediaItem> = emptyList(),
) {
    val isEmpty: Boolean
        get() = !isRefreshing && items.isEmpty()
}

sealed interface DownloadHistoryAction {
    data object RefreshRequested : DownloadHistoryAction
    data object StopClicked : DownloadHistoryAction
    data class MediaClicked(val item: DownloadedMediaItem) : DownloadHistoryAction
}
