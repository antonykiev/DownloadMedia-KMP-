package com.media.downloader.feature.pasteurl.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.media.downloader.feature.pasteurl.domain.model.UrlValidationResult
import com.media.downloader.feature.pasteurl.domain.service.YouTubeUrlValidator
import com.media.downloader.feature.pasteurl.domain.usecase.InspectDownloadFormatsUseCase
import com.media.downloader.feature.pasteurl.domain.usecase.ObserveRecentUrlsUseCase
import com.media.downloader.feature.pasteurl.domain.usecase.SavePreparedDownloadUseCase
import com.media.downloader.feature.pasteurl.domain.usecase.SaveRecentUrlUseCase
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Inject
class PasteUrlViewModel(
    observeRecentUrls: ObserveRecentUrlsUseCase,
    private val saveRecentUrl: SaveRecentUrlUseCase,
    private val inspectDownloadFormats: InspectDownloadFormatsUseCase,
    private val savePreparedDownload: SavePreparedDownloadUseCase,
    private val validator: YouTubeUrlValidator,
) : ViewModel() {
    private val draft = MutableStateFlow(PasteUrlDraft.DEFAULT)
    private var autoInspectJob: Job? = null

    val state = combine(
        draft,
        observeRecentUrls(),
    ) { draftState, recentUrls ->
        PasteUrlUiState(
            urlInput = draftState.urlInput,
            validationMessage = draftState.validationMessage,
            statusMessage = draftState.statusMessage,
            isInspecting = draftState.isInspecting,
            isDownloading = draftState.isDownloading,
            canInspect = validator.canSubmit(draftState.urlInput) && !draftState.isInspecting,
            inspection = draftState.inspection,
            selectedFormatId = draftState.selectedFormatId,
            downloadProgress = draftState.downloadProgress,
            downloadProgressLabel = draftState.downloadProgressLabel,
            recentUrls = recentUrls,
            savedArtifact = draftState.savedArtifact,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PasteUrlUiState.DEFAULT,
    )

    fun onAction(action: PasteUrlAction) {
        when (action) {
            is PasteUrlAction.UrlChanged -> {
                handleUrlChanged(action.value, autoInspect = true)
            }

            PasteUrlAction.InspectClicked -> inspect()

            is PasteUrlAction.RecentUrlClicked -> {
                handleUrlChanged(action.value, autoInspect = true)
            }

            is PasteUrlAction.FormatSelected -> {
                draft.update {
                    it.copy(
                        selectedFormatId = action.formatId,
                        savedArtifact = null,
                    )
                }
            }

            PasteUrlAction.DownloadClicked -> saveDownloadPackage()

            PasteUrlAction.StatusDismissed -> {
                draft.update { it.copy(statusMessage = null) }
            }
        }
    }

    private fun handleUrlChanged(
        newValue: String,
        autoInspect: Boolean,
    ) {
        autoInspectJob?.cancel()
        draft.update { current ->
            val normalizedInput = newValue.trim()
            val shouldResetInspection = normalizedInput != current.inspection?.sourceUrl
            current.copy(
                urlInput = newValue,
                validationMessage = null,
                inspection = if (shouldResetInspection) null else current.inspection,
                selectedFormatId = if (shouldResetInspection) null else current.selectedFormatId,
                savedArtifact = if (shouldResetInspection) null else current.savedArtifact,
                downloadProgress = if (shouldResetInspection) 0f else current.downloadProgress,
                downloadProgressLabel = if (shouldResetInspection) {
                    "Waiting for download"
                } else {
                    current.downloadProgressLabel
                },
            )
        }
        if (!autoInspect) return

        autoInspectJob = viewModelScope.launch {
            delay(350)
            val snapshot = draft.value
            if (snapshot.isInspecting || snapshot.isDownloading) return@launch
            val validation = validator.validate(snapshot.urlInput)
            if (validation is UrlValidationResult.Valid &&
                validation.normalizedUrl != snapshot.inspection?.sourceUrl
            ) {
                inspect()
            }
        }
    }

    private fun inspect() {
        when (val result = validator.validate(draft.value.urlInput)) {
            is UrlValidationResult.Invalid -> {
                draft.update { it.copy(validationMessage = result.reason) }
            }

            is UrlValidationResult.Valid -> {
                viewModelScope.launch {
                    draft.update {
                        it.copy(
                            isInspecting = true,
                            validationMessage = null,
                            statusMessage = null,
                            savedArtifact = null,
                            downloadProgress = 0f,
                            downloadProgressLabel = "Inspecting available formats",
                        )
                    }
                    val inspectionResult = runCatching {
                        inspectDownloadFormats(
                            normalizedUrl = result.normalizedUrl,
                            videoId = result.videoId,
                        )
                    }
                    inspectionResult
                        .onSuccess { inspection ->
                            saveRecentUrl(result.normalizedUrl)
                            draft.update {
                                it.copy(
                                    urlInput = result.normalizedUrl,
                                    isInspecting = false,
                                    inspection = inspection,
                                    selectedFormatId = inspection.formats.firstOrNull { format ->
                                        format.recommended
                                    }?.id ?: inspection.formats.firstOrNull()?.id,
                                    statusMessage = "Preview ready. Pick a format and save the package to device.",
                                    downloadProgress = 0f,
                                    downloadProgressLabel = "Formats inspected",
                                )
                            }
                        }
                        .onFailure {
                            draft.update {
                                it.copy(
                                    isInspecting = false,
                                    validationMessage = "Could not inspect this link right now. Check the URL or try again.",
                                )
                            }
                        }
                }
            }
        }
    }

    private fun saveDownloadPackage() {
        val currentDraft = draft.value
        val inspection = currentDraft.inspection ?: return
        val selectedFormat = inspection.formats.firstOrNull { it.id == currentDraft.selectedFormatId } ?: return

        Log.d("PasteUrlViewModel", "currentDraft: $currentDraft")
        Log.d("PasteUrlViewModel", "selectedFormat: $selectedFormat")

        viewModelScope.launch {
            draft.update {
                it.copy(
                    isDownloading = true,
                    statusMessage = null,
                    savedArtifact = null,
                    downloadProgress = 0.04f,
                    downloadProgressLabel = "Preparing ${selectedFormat.containerLabel} package",
                )
            }
            simulateProgress(
                labels = listOf(
                    "Fetching preview assets",
                    "Preparing ${selectedFormat.qualityLabel} ${selectedFormat.type.name.lowercase()} profile",
                    "Writing local download package",
                    "Finalizing saved files",
                ),
            )
            runCatching {
                savePreparedDownload(
                    preview = inspection.preview,
                    format = selectedFormat,
                    sourceUrl = inspection.sourceUrl,
                )
            }.onSuccess { savedArtifact ->
                draft.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 1f,
                        downloadProgressLabel = "Saved to device",
                        savedArtifact = savedArtifact,
                        statusMessage = "Saved locally. The final media transport engine can plug into this same flow next.",
                    )
                }
            }.onFailure {
                draft.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgressLabel = "Save failed",
                        statusMessage = "The app could not save the prepared download package.",
                    )
                }
            }
        }
    }

    private suspend fun simulateProgress(labels: List<String>) {
        val progressPoints = listOf(0.16f, 0.38f, 0.71f, 0.92f)
        labels.zip(progressPoints).forEach { (label, progress) ->
            delay(220)
            draft.update {
                it.copy(
                    downloadProgress = progress,
                    downloadProgressLabel = label,
                )
            }
        }
    }
}

private data class PasteUrlDraft(
    val urlInput: String,
    val validationMessage: String?,
    val statusMessage: String?,
    val isInspecting: Boolean,
    val isDownloading: Boolean,
    val inspection: com.media.downloader.feature.pasteurl.domain.model.DownloadInspection?,
    val selectedFormatId: String?,
    val downloadProgress: Float,
    val downloadProgressLabel: String,
    val savedArtifact: com.media.downloader.feature.pasteurl.domain.model.SavedDownloadArtifact?,
) {
    companion object {
        val DEFAULT = PasteUrlDraft(
            urlInput = "",
            validationMessage = null,
            statusMessage = null,
            isInspecting = false,
            isDownloading = false,
            inspection = null,
            selectedFormatId = null,
            downloadProgress = 0f,
            downloadProgressLabel = "Waiting for download",
            savedArtifact = null,
        )
    }
}
