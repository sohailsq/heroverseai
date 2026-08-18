package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query

/**
 * The downloaded catalog, cached verbatim.
 *
 * The catalog is small (tens of titles) and always consumed as a whole, so it is
 * stored as one JSON blob rather than shredded across relational tables. That
 * keeps the schema stable when the server adds fields — no migration is needed
 * for a new column, only a new field on the DTO.
 */
@Entity(tableName = "catalog_cache")
data class CatalogCacheEntity(
    // Single-row table.
    @PrimaryKey val id: Int = SINGLETON_ID,
    val catalogVersion: String,
    val payloadJson: String,
    val fetchedAt: Long
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}

@Dao
interface CatalogCacheDao {

    @Query("SELECT * FROM catalog_cache WHERE id = :id LIMIT 1")
    suspend fun get(id: Int = CatalogCacheEntity.SINGLETON_ID): CatalogCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(entity: CatalogCacheEntity)

    @Query("DELETE FROM catalog_cache")
    suspend fun clear()
}
