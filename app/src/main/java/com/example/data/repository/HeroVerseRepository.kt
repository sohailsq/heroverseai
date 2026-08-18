package com.example.data.repository

import com.example.data.dataset.HeroUniverseData
import com.example.data.local.WatchItemDao
import com.example.data.local.WatchItemEntity
import com.example.data.model.AchievementBadge
import com.example.data.model.HeroCharacter
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.SuperTeam
import com.example.data.model.SuperUniverse
import com.example.data.model.TimelineNode
import com.example.data.model.UniverseType
import com.example.data.model.WatchStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class HeroVerseRepository(
    private val watchItemDao: WatchItemDao
) {
    fun getAllMedia(): List<MediaItem> = HeroUniverseData.mediaItems

    fun getMediaById(id: String): MediaItem? = HeroUniverseData.mediaItems.find { it.id == id }

    fun getAllCharacters(): List<HeroCharacter> = HeroUniverseData.characters

    fun getCharacterById(id: String): HeroCharacter? = HeroUniverseData.characters.find { it.id == id }

    fun getAllTeams(): List<SuperTeam> = HeroUniverseData.teams

    fun getTeamById(id: String): SuperTeam? = HeroUniverseData.teams.find { it.id == id }

    fun getAllUniverses(): List<SuperUniverse> = HeroUniverseData.universes

    fun getUniverseById(id: String): SuperUniverse? = HeroUniverseData.universes.find { it.id == id || it.code.id == id }

    // Room DB Observation Flows
    val allWatchItemsFlow: Flow<List<WatchItemEntity>> = watchItemDao.getAllWatchItems()

    fun getWatchItemFlow(mediaId: String): Flow<WatchItemEntity?> = watchItemDao.getWatchItemFlow(mediaId)

    suspend fun getWatchItem(mediaId: String): WatchItemEntity? = watchItemDao.getWatchItem(mediaId)

    suspend fun setWatchStatus(mediaId: String, status: WatchStatus) {
        val existing = watchItemDao.getWatchItem(mediaId)
        val updated = existing?.copy(
            watchStatus = status.name,
            updatedAt = System.currentTimeMillis()
        ) ?: WatchItemEntity(
            mediaId = mediaId,
            watchStatus = status.name
        )
        watchItemDao.insertOrUpdate(updated)
    }

    suspend fun toggleFavorite(mediaId: String) {
        val existing = watchItemDao.getWatchItem(mediaId)
        val currentFav = existing?.isFavorite ?: false
        val updated = existing?.copy(
            isFavorite = !currentFav,
            updatedAt = System.currentTimeMillis()
        ) ?: WatchItemEntity(
            mediaId = mediaId,
            watchStatus = WatchStatus.NONE.name,
            isFavorite = true
        )
        watchItemDao.insertOrUpdate(updated)
    }

    suspend fun saveRating(mediaId: String, rating: Float, notes: String = "") {
        val existing = watchItemDao.getWatchItem(mediaId)
        val updated = existing?.copy(
            userRating = rating,
            userNotes = if (notes.isNotEmpty()) notes else existing.userNotes,
            updatedAt = System.currentTimeMillis()
        ) ?: WatchItemEntity(
            mediaId = mediaId,
            watchStatus = WatchStatus.WATCHED.name,
            userRating = rating,
            userNotes = notes
        )
        watchItemDao.insertOrUpdate(updated)
    }

    suspend fun removeWatchItem(mediaId: String) {
        watchItemDao.delete(mediaId)
    }

    // Recommendation Engine:
    fun getRecommendations(watchItems: List<WatchItemEntity>): List<MediaItem> {
        val watchedOrFavoritedIds = watchItems
            .filter { it.watchStatus == WatchStatus.WATCHED.name || it.watchStatus == WatchStatus.WATCHING.name || it.isFavorite }
            .map { it.mediaId }
            .toSet()

        if (watchedOrFavoritedIds.isEmpty()) {
            // Default high-rated top trending recommendations
            return HeroUniverseData.mediaItems.sortedByDescending { it.rating }.take(5)
        }

        val watchedItems = HeroUniverseData.mediaItems.filter { it.id in watchedOrFavoritedIds }
        val preferredUniverses = watchedItems.map { it.universe }.groupingBy { it }.eachCount()
        val preferredGenres = watchedItems.flatMap { it.genres }.groupingBy { it }.eachCount()

        return HeroUniverseData.mediaItems
            .filter { it.id !in watchedOrFavoritedIds }
            .sortedByDescending { item ->
                var score = item.rating
                if (item.universe in preferredUniverses) score += (preferredUniverses[item.universe] ?: 0) * 1.5
                score += item.genres.count { it in preferredGenres } * 0.8
                score
            }
            .take(6)
    }

    // Timeline Generation:
    fun getTimelineNodes(universeFilter: UniverseType?, isChronologicalStoryOrder: Boolean): List<TimelineNode> {
        var items = HeroUniverseData.mediaItems
        if (universeFilter != null) {
            items = items.filter { it.universe == universeFilter }
        }

        val sorted = if (isChronologicalStoryOrder) {
            items.sortedWith(compareBy<MediaItem> { it.timelineYear }.thenBy { it.storyOrderNumber })
        } else {
            items.sortedWith(compareBy<MediaItem> { it.releaseYear }.thenBy { it.releaseOrderNumber })
        }

        return sorted.map { item ->
            TimelineNode(
                mediaId = item.id,
                title = item.title,
                releaseYear = item.releaseYear,
                storyYearText = if (item.timelineYear < 2000) "Year ${item.timelineYear}" else "${item.timelineYear} A.D.",
                universe = item.universe,
                phase = item.phaseOrEra,
                type = item.type,
                rating = item.rating,
                durationOrSeasons = if (item.type == MediaType.MOVIE || item.type == MediaType.ANIMATED_MOVIE) "${item.durationMinutes}m" else "${item.seasonsCount} Season(s)",
                keyEventDescription = item.tagLine.ifEmpty { item.overview.take(80) + "..." }
            )
        }
    }

    // Dynamic Achievements Evaluator:
    fun calculateAchievements(
        watchItems: List<WatchItemEntity>,
        exploredCharacterCount: Int,
        exploredTimeline: Boolean
    ): List<AchievementBadge> {
        val watchedCount = watchItems.count { it.watchStatus == WatchStatus.WATCHED.name }
        val mcuWatched = watchItems.count { entity ->
            val media = getMediaById(entity.mediaId)
            media?.universe == UniverseType.MCU && (entity.watchStatus != WatchStatus.NONE.name || entity.isFavorite)
        }
        val dcuWatched = watchItems.count { entity ->
            val media = getMediaById(entity.mediaId)
            (media?.universe == UniverseType.DCU || media?.universe == UniverseType.ANIMATED_DC) &&
                    (entity.watchStatus != WatchStatus.NONE.name || entity.isFavorite)
        }
        val animWatched = watchItems.count { entity ->
            val media = getMediaById(entity.mediaId)
            (media?.type == MediaType.ANIMATED_MOVIE || media?.type == MediaType.ANIMATED_SERIES) &&
                    (entity.watchStatus != WatchStatus.NONE.name || entity.isFavorite)
        }

        return listOf(
            AchievementBadge(
                id = "origin_story",
                title = "Origin Story Expert",
                description = "Explore 5 superhero origin biographies.",
                iconName = "AutoAwesome",
                requiredCount = 5,
                currentCount = exploredCharacterCount.coerceAtMost(5),
                isUnlocked = exploredCharacterCount >= 5
            ),
            AchievementBadge(
                id = "marvel_explorer",
                title = "Marvel Explorer",
                description = "Track 3 Marvel Cinematic Universe titles.",
                iconName = "Shield",
                requiredCount = 3,
                currentCount = mcuWatched.coerceAtMost(3),
                isUnlocked = mcuWatched >= 3
            ),
            AchievementBadge(
                id = "dc_explorer",
                title = "DC Explorer",
                description = "Track or rate 3 DC Universe titles.",
                iconName = "FlashOn",
                requiredCount = 3,
                currentCount = dcuWatched.coerceAtMost(3),
                isUnlocked = dcuWatched >= 3
            ),
            AchievementBadge(
                id = "animation_master",
                title = "Animation Master",
                description = "Discover 2 superhero animated masterpieces.",
                iconName = "Movie",
                requiredCount = 2,
                currentCount = animWatched.coerceAtMost(2),
                isUnlocked = animWatched >= 2
            ),
            AchievementBadge(
                id = "superhero_historian",
                title = "Superhero Historian",
                description = "Explore the interactive chronological timeline.",
                iconName = "Timeline",
                requiredCount = 1,
                currentCount = if (exploredTimeline) 1 else 0,
                isUnlocked = exploredTimeline
            ),
            AchievementBadge(
                id = "veteran_watcher",
                title = "Multiverse Veteran",
                description = "Mark 5 movies or shows as watched.",
                iconName = "Star",
                requiredCount = 5,
                currentCount = watchedCount.coerceAtMost(5),
                isUnlocked = watchedCount >= 5
            )
        )
    }
}
