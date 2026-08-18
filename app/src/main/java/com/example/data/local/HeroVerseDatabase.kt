package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [WatchItemEntity::class], version = 1, exportSchema = false)
abstract class HeroVerseDatabase : RoomDatabase() {

    abstract fun watchItemDao(): WatchItemDao

    companion object {
        @Volatile
        private var INSTANCE: HeroVerseDatabase? = null

        fun getDatabase(context: Context): HeroVerseDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HeroVerseDatabase::class.java,
                    "heroverse_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
