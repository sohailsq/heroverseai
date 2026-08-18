package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "watch_items")
data class WatchItemEntity(
    @PrimaryKey
    val mediaId: String,
    val watchStatus: String, // "WANT_TO_WATCH", "WATCHING", "WATCHED", "NONE"
    val isFavorite: Boolean = false,
    val userRating: Float = 0f, // 0 to 10
    val progressPercent: Int = 0, // 0 to 100
    val userNotes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
