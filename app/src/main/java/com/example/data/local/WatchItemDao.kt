package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchItemDao {

    @Query("SELECT * FROM watch_items")
    fun getAllWatchItems(): Flow<List<WatchItemEntity>>

    /** One-shot read, for building a sync payload. */
    @Query("SELECT * FROM watch_items")
    suspend fun getAllWatchItemsOnce(): List<WatchItemEntity>

    @Query("SELECT * FROM watch_items WHERE mediaId = :mediaId LIMIT 1")
    fun getWatchItemFlow(mediaId: String): Flow<WatchItemEntity?>

    @Query("SELECT * FROM watch_items WHERE mediaId = :mediaId LIMIT 1")
    suspend fun getWatchItem(mediaId: String): WatchItemEntity?

    @Query("SELECT * FROM watch_items WHERE watchStatus = :status")
    fun getItemsByStatus(status: String): Flow<List<WatchItemEntity>>

    @Query("SELECT * FROM watch_items WHERE isFavorite = 1")
    fun getFavorites(): Flow<List<WatchItemEntity>>

    @Query("SELECT * FROM watch_items WHERE userRating > 0")
    fun getRatedItems(): Flow<List<WatchItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(item: WatchItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<WatchItemEntity>)

    @Update
    suspend fun update(item: WatchItemEntity)

    @Query("DELETE FROM watch_items WHERE mediaId = :mediaId")
    suspend fun delete(mediaId: String)

    @Query("DELETE FROM watch_items")
    suspend fun clearAll()

    /**
     * Replaces the whole table with the server's post-sync state.
     *
     * Transactional so observers of [getAllWatchItems] never see the empty window
     * between the delete and the insert.
     */
    @Transaction
    suspend fun replaceAll(items: List<WatchItemEntity>) {
        clearAll()
        insertAll(items)
    }
}
