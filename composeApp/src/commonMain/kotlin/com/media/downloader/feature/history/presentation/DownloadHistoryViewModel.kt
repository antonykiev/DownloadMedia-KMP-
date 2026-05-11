package com.media.downloader.feature.history.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.media.downloader.feature.history.domain.repository.DownloadedMediaRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Inject
class DownloadHistoryViewModel(
    private val repository: DownloadedMediaRepository,
    private val playbackController: DownloadedMediaPlaybackController,
) : ViewModel() {
    private val refreshing = MutableStateFlow(false)

    val state = combine(
        refreshing,
        repository.observeDownloadedMedia(),
    ) { isRefreshing, items ->
        DownloadHistoryUiState(
            isRefreshing = isRefreshing,
            items = items,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DownloadHistoryUiState(isRefreshing = true),
    )

    val playbackState = playbackController.playbackState

    fun onAction(action: DownloadHistoryAction) {
        Log.d("DownloadHistoryViewModel", "onAction: $action")
        when (action) {
            DownloadHistoryAction.RefreshRequested -> refresh()
            DownloadHistoryAction.StopClicked -> playbackController.stop()
            is DownloadHistoryAction.MediaClicked -> playbackController.playOrToggle(action.item)
        }
    }

    fun refresh() {
        viewModelScope.launch {
            refreshing.update { true }
            repository.refreshDownloadedMedia()
            refreshing.update { false }
        }
    }
}
