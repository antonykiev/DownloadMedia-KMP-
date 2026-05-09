package com.media.downloader.feature.pasteurl.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.media.downloader.feature.history.data.local.DownloadedMediaDao
import com.media.downloader.feature.history.data.local.DownloadedMediaEntity

@Database(
    entities = [RecentUrlEntity::class, DownloadedMediaEntity::class],
    version = 3,
    exportSchema = true,
)
abstract class MediaDownloaderDatabase : RoomDatabase() {
    abstract fun recentUrlDao(): RecentUrlDao
    abstract fun downloadedMediaDao(): DownloadedMediaDao
}
