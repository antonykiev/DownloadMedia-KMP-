package com.media.downloader.feature.pasteurl.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentUrlDao {
    @Query(
        """
        SELECT * FROM recent_urls
        ORDER BY savedAtEpochMillis DESC
        LIMIT :limit
        """,
    )
    fun observeRecentUrls(limit: Int): Flow<List<RecentUrlEntity>>

    @Query("DELETE FROM recent_urls WHERE normalizedUrl = :normalizedUrl")
    suspend fun deleteByNormalizedUrl(normalizedUrl: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(url: RecentUrlEntity)

    @Query(
        """
        DELETE FROM recent_urls
        WHERE id NOT IN (
            SELECT id FROM recent_urls
            ORDER BY savedAtEpochMillis DESC
            LIMIT :keepCount
        )
        """,
    )
    suspend fun trimToLatest(keepCount: Int)
}
