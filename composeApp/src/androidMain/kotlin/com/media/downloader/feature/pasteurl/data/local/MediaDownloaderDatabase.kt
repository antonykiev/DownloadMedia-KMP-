package com.media.downloader.feature.pasteurl.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [RecentUrlEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class MediaDownloaderDatabase : RoomDatabase() {
    abstract fun recentUrlDao(): RecentUrlDao
}
