package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.execSQL

@Database(
    entities = [WatchItemEntity::class, CatalogCacheEntity::class],
    version = 2,
    exportSchema = false
)
abstract class HeroVerseDatabase : RoomDatabase() {

    abstract fun watchItemDao(): WatchItemDao

    abstract fun catalogCacheDao(): CatalogCacheDao

    companion object {
        @Volatile
        private var INSTANCE: HeroVerseDatabase? = null

        fun getDatabase(context: Context): HeroVerseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HeroVerseDatabase::class.java,
                    "heroverse_database"
                )
                    // v1 -> v2 only adds the catalog cache, which is derived data that
                    // re-downloads on next launch. Watchlist rows are the only thing
                    // worth preserving, and a destructive migration would drop them,
                    // so migrate explicitly instead.
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(connection: androidx.sqlite.SQLiteConnection) {
                connection.execSQL(
                    "CREATE TABLE IF NOT EXISTS `catalog_cache` (" +
                        "`id` INTEGER NOT NULL, " +
                        "`catalogVersion` TEXT NOT NULL, " +
                        "`payloadJson` TEXT NOT NULL, " +
                        "`fetchedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
            }
        }
    }
}
