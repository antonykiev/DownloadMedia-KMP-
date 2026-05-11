package com.media.downloader.feature.pasteurl.domain.model

sealed interface UrlValidationResult {
    data class Valid(
        val normalizedUrl: String,
        val videoId: String,
    ) : UrlValidationResult

    data class Invalid(val reason: String) : UrlValidationResult
}
