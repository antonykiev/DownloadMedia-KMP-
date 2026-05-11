package com.media.downloader.feature.pasteurl.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recent_urls")
data class RecentUrlEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val normalizedUrl: String,
    val savedAtEpochMillis: Long,
)
