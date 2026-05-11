package com.media.downloader.feature.pasteurl.domain.model

data class RecentUrl(
    val id: Long,
    val normalizedUrl: String,
    val savedAtEpochMillis: Long,
) {
    val hostLabel: String
        get() = normalizedUrl
            .substringAfter("://", normalizedUrl)
            .substringBefore("/")
            .removePrefix("www.")
}
