package com.media.downloader.feature.history.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadedMediaDao {
    @Query(
        """
        SELECT * FROM downloaded_media
        ORDER BY savedAtEpochMillis DESC
        """,
    )
    fun observeDownloadedMedia(): Flow<List<DownloadedMediaEntity>>

    @Query("DELETE FROM downloaded_media")
    suspend fun clearAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<DownloadedMediaEntity>)

    @Query("UPDATE downloaded_media SET lastPositionMs = :positionMs WHERE filePath = :filePath")
    suspend fun updateLastPosition(filePath: String, positionMs: Long)
}
