package com.media.downloader.feature.pasteurl.presentation

import com.media.downloader.feature.pasteurl.domain.model.DownloadFormatType
import com.media.downloader.feature.pasteurl.domain.model.DownloadInspection
import com.media.downloader.feature.pasteurl.domain.model.DownloadableFormat
import com.media.downloader.feature.pasteurl.domain.model.RecentUrl
import com.media.downloader.feature.pasteurl.domain.model.SavedDownloadArtifact

data class PasteUrlUiState(
    val urlInput: String = "",
    val validationMessage: String? = null,
    val statusMessage: String? = null,
    val isInspecting: Boolean = false,
    val isDownloading: Boolean = false,
    val canInspect: Boolean = false,
    val inspection: DownloadInspection? = null,
    val selectedFormatId: String? = null,
    val downloadProgress: Float = 0f,
    val downloadProgressLabel: String = "Waiting for download",
    val recentUrls: List<RecentUrl> = emptyList(),
    val savedArtifact: SavedDownloadArtifact? = null,
) {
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
    data class UrlChanged(val value: String) : PasteUrlAction

    data object InspectClicked : PasteUrlAction

    data class RecentUrlClicked(val value: String) : PasteUrlAction

    data class FormatSelected(val formatId: String) : PasteUrlAction

    data object DownloadClicked : PasteUrlAction

    data object StatusDismissed : PasteUrlAction
}
