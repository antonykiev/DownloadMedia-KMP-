package com.media.downloader

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform