package com.media.downloader.feature.pasteurl.presentation

import com.media.downloader.feature.pasteurl.domain.model.DownloadFormatType
import com.media.downloader.feature.pasteurl.domain.model.DownloadInspection
import com.media.downloader.feature.pasteurl.domain.model.DownloadableFormat
import com.media.downloader.feature.pasteurl.domain.model.RecentUrl
import com.media.downloader.feature.pasteurl.domain.model.SavedDownloadArtifact

data class PasteUrlUiState(
    val urlInput: String,
    val validationMessage: String?,
    val statusMessage: String?,
    val isInspecting: Boolean,
    val isDownloading: Boolean,
    val canInspect: Boolean,
    val inspection: DownloadInspection?,
    val selectedFormatId: String?,
    val downloadProgress: Float,
    val downloadProgressLabel: String,
    val recentUrls: List<RecentUrl>,
    val savedArtifact: SavedDownloadArtifact?,
) {
    companion object {
        val DEFAULT = PasteUrlUiState(
            urlInput = "",
            validationMessage = null,
            statusMessage = null,
            isInspecting = false,
            isDownloading = false,
            canInspect = false,
            inspection = null,
            selectedFormatId = null,
            downloadProgress = 0f,
            downloadProgressLabel = "Waiting for download",
            recentUrls = emptyList(),
            savedArtifact = null,
        )
    }

    val selectedFormat: DownloadableFormat?
        get() = inspection?.formats?.firstOrNull { it.id == selectedFormatId }

    val hasPreview: Boolean
        get() = inspection != null

    val videoFormats: List<DownloadableFormat>
        get() = inspection?.formats?.filter { it.type == DownloadFormatType.Video }.orEmpty()

    val audioFormats: List<DownloadableFormat>
        get() = inspection?.formats?.filter { it.type == DownloadFormatType.Audio }.orEmpty()

    val canDownload: Boolean
        get() = selectedFormat != null && !isDownloading && inspection != null
}

sealed interface PasteUrlAction {
    data object InspectClicked : PasteUrlAction
    data object DownloadClicked : PasteUrlAction
    data object StatusDismissed : PasteUrlAction
    data class UrlChanged(val value: String) : PasteUrlAction
    data class RecentUrlClicked(val value: String) : PasteUrlAction
    data class FormatSelected(val formatId: String) : PasteUrlAction
}