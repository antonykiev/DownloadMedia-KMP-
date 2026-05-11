package com.media.downloader.feature.pasteurl.domain.service

import com.media.downloader.feature.pasteurl.domain.model.UrlValidationResult
import dev.zacsweers.metro.Inject

@Inject
class YouTubeUrlValidator {
    fun canSubmit(rawUrl: String): Boolean {
        return validate(rawUrl) is UrlValidationResult.Valid
    }

    fun validate(rawUrl: String): UrlValidationResult {
        val candidate = rawUrl.trim()
        if (candidate.isEmpty()) {
            return UrlValidationResult.Invalid("Paste a YouTube link to continue.")
        }

        val normalizedInput = if (candidate.contains("://")) candidate else "https://$candidate"
        
        // Basic parsing logic to avoid java.net.URI
        val scheme = normalizedInput.substringBefore("://").lowercase()
        if (scheme !in setOf("http", "https")) {
            return UrlValidationResult.Invalid("Only http and https links are supported.")
        }

        val afterScheme = normalizedInput.substringAfter("://")
        val hostAndPath = afterScheme.substringBefore("?")
        val host = hostAndPath.substringBefore("/").lowercase().removePrefix("www.")
        val path = if (hostAndPath.contains("/")) "/${hostAndPath.substringAfter("/")}" else ""
        val query = if (afterScheme.contains("?")) afterScheme.substringAfter("?") else null

        if (host.isEmpty()) {
            return UrlValidationResult.Invalid("The URL is missing a valid host.")
        }

        val isSupportedHost = host in setOf(
            "youtube.com",
            "m.youtube.com",
            "music.youtube.com",
            "youtu.be",
        )
        if (!isSupportedHost) {
            return UrlValidationResult.Invalid("Use a YouTube or youtu.be link here.")
        }

        val videoId = extractVideoId(host, path, query)
            ?: return UrlValidationResult.Invalid("The URL is missing a valid YouTube video id.")

        val normalizedUrl = canonicalWatchUrl(videoId)

        return UrlValidationResult.Valid(
            normalizedUrl = normalizedUrl,
            videoId = videoId,
        )
    }

    private fun extractVideoId(host: String, path: String, query: String?): String? {
        return when (host) {
            "youtu.be" -> path
                .trim('/')
                .substringBefore('/')
                .takeIf(::looksLikeVideoId)

            else -> {
                val queryVideoId = queryParameter(query, "v")
                val shortsVideoId = path
                    .substringAfter("/shorts/", missingDelimiterValue = "")
                    .substringBefore('/')
                listOf(queryVideoId, shortsVideoId)
                    .firstOrNull(::looksLikeVideoId)
            }
        }
    }

    private fun queryParameter(rawQuery: String?, key: String): String? {
        return rawQuery
            ?.split("&")
            ?.firstOrNull { entry -> entry.substringBefore("=") == key }
            ?.substringAfter("=", missingDelimiterValue = "")
            ?.takeIf { it.isNotBlank() }
    }

    private fun looksLikeVideoId(value: String?): Boolean {
        return value != null && value.length >= 6
    }

    private fun canonicalWatchUrl(videoId: String): String {
        return "https://www.youtube.com/watch?v=$videoId"
    }
}
