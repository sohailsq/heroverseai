package com.example.data.repository

import android.util.Log
import com.example.data.dataset.HeroUniverseData
import com.example.data.local.CatalogCacheDao
import com.example.data.local.CatalogCacheEntity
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
import com.example.data.prefs.Session
import com.example.data.prefs.SessionStore
import com.example.data.remote.BootstrapDto
import com.example.data.remote.HeroVerseApi
import com.example.data.remote.LoginRequest
import com.example.data.remote.RegisterRequest
import com.example.data.remote.SyncRequest
import com.example.data.remote.toDomain
import com.example.data.remote.toDto
import com.example.data.remote.toEntity
import com.squareup.moshi.Moshi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Whole-catalog snapshot the UI renders from, regardless of where it came from. */
data class Catalog(
    val media: List<MediaItem>,
    val characters: List<HeroCharacter>,
    val teams: List<SuperTeam>,
    val universes: List<SuperUniverse>,
    val source: Source
) {
    enum class Source { BUNDLED, CACHE, NETWORK }

    companion object {
        val bundled = Catalog(
            media = HeroUniverseData.mediaItems,
            characters = HeroUniverseData.characters,
            teams = HeroUniverseData.teams,
            universes = HeroUniverseData.universes,
            source = Source.BUNDLED
        )
    }
}

/** Connection state, surfaced in the UI so "offline" is never silent. */
sealed interface SyncState {
    data object Idle : SyncState
    data object Syncing : SyncState
    data class Online(val catalogVersion: String) : SyncState
    data class Offline(val reason: String) : SyncState
}

/**
 * Single source of truth for content and watchlist state.
 *
 * Offline-first by construction: reads are always served immediately from the
 * bundled dataset or the local cache, and the network only ever *upgrades* what
 * is already on screen. Nothing in the UI blocks on a request.
 */
class HeroVerseRepository(
    private val watchItemDao: WatchItemDao,
    private val catalogCacheDao: CatalogCacheDao,
    private val api: HeroVerseApi,
    private val sessionStore: SessionStore,
    moshi: Moshi
) {
    private companion object {
        const val TAG = "HeroVerseRepo"
    }

    private val bootstrapAdapter = moshi.adapter(BootstrapDto::class.java)

    private val _catalog = MutableStateFlow(Catalog.bundled)
    val catalog = _catalog.asStateFlow()

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState = _syncState.asStateFlow()

    // ------------------------------------------------------------- catalog

    /** Loads the cached catalog, if any. Call before [refreshCatalog]. */
    suspend fun loadCachedCatalog() {
        val cached = runCatching { catalogCacheDao.get() }.getOrNull() ?: return
        val parsed = runCatching { bootstrapAdapter.fromJson(cached.payloadJson) }.getOrNull()
        if (parsed != null && parsed.media.isNotEmpty()) {
            _catalog.value = parsed.toCatalog(Catalog.Source.CACHE)
        }
    }

    /**
     * Refreshes from the server when its catalog differs from what is cached.
     * Failures are non-fatal: the app keeps running on cached or bundled data.
     */
    suspend fun refreshCatalog(force: Boolean = false) {
        _syncState.value = SyncState.Syncing
        try {
            val health = api.health()
            val cachedVersion = catalogCacheDao.get()?.catalogVersion

            if (!force && cachedVersion == health.catalogVersion && _catalog.value.media.isNotEmpty()
                && _catalog.value.source != Catalog.Source.BUNDLED
            ) {
                _syncState.value = SyncState.Online(health.catalogVersion)
                return
            }

            val bootstrap = api.bootstrap()
            if (bootstrap.media.isEmpty()) {
                _syncState.value = SyncState.Online(health.catalogVersion)
                return
            }

            _catalog.value = bootstrap.toCatalog(Catalog.Source.NETWORK)
            catalogCacheDao.save(
                CatalogCacheEntity(
                    catalogVersion = bootstrap.catalogVersion,
                    payloadJson = bootstrapAdapter.toJson(bootstrap),
                    fetchedAt = System.currentTimeMillis()
                )
            )
            sessionStore.saveCatalogVersion(bootstrap.catalogVersion)
            _syncState.value = SyncState.Online(bootstrap.catalogVersion)
        } catch (e: Exception) {
            Log.i(TAG, "Catalog refresh failed; continuing offline: ${e.message}")
            _syncState.value = SyncState.Offline(e.friendlyMessage())
        }
    }

    private fun BootstrapDto.toCatalog(source: Catalog.Source) = Catalog(
        media = media.map { it.toDomain() },
        characters = characters.map { it.toDomain() },
        teams = teams.map { it.toDomain() },
        universes = universes.map { it.toDomain() },
        source = source
    )

    // Accessors read the current snapshot, so they follow whichever source is live.
    private val snapshot get() = _catalog.value

    fun getAllMedia(): List<MediaItem> = snapshot.media
    fun getMediaById(id: String): MediaItem? = snapshot.media.find { it.id == id }
    fun getAllCharacters(): List<HeroCharacter> = snapshot.characters
    fun getCharacterById(id: String): HeroCharacter? = snapshot.characters.find { it.id == id }
    fun getAllTeams(): List<SuperTeam> = snapshot.teams
    fun getTeamById(id: String): SuperTeam? = snapshot.teams.find { it.id == id }
    fun getAllUniverses(): List<SuperUniverse> = snapshot.universes
    fun getUniverseById(id: String): SuperUniverse? =
        snapshot.universes.find { it.id == id || it.code.id == id }

    // ---------------------------------------------------------------- auth

    suspend fun register(email: String, password: String, displayName: String): Result<Session> =
        runCatching {
            val response = api.register(RegisterRequest(email, password, displayName))
            response.toSession().also { sessionStore.save(it) }
        }.onSuccess { pushLocalWatchlist() }
            .mapError()

    suspend fun login(email: String, password: String): Result<Session> =
        runCatching {
            val response = api.login(LoginRequest(email, password))
            response.toSession().also { sessionStore.save(it) }
        }.onSuccess { pushLocalWatchlist() }
            .mapError()

    suspend fun logout() {
        sessionStore.clear()
    }

    private fun com.example.data.remote.AuthResponse.toSession() = Session(
        token = token,
        userId = user.id,
        email = user.email,
        displayName = user.displayName
    )

    val sessionFlow: Flow<Session?> = sessionStore.session

    // ----------------------------------------------------------- watchlist

    val allWatchItemsFlow: Flow<List<WatchItemEntity>> = watchItemDao.getAllWatchItems()

    fun getWatchItemFlow(mediaId: String): Flow<WatchItemEntity?> =
        watchItemDao.getWatchItemFlow(mediaId)

    suspend fun getWatchItem(mediaId: String): WatchItemEntity? = watchItemDao.getWatchItem(mediaId)

    suspend fun setWatchStatus(mediaId: String, status: WatchStatus) {
        val existing = watchItemDao.getWatchItem(mediaId)
        watchItemDao.insertOrUpdate(
            existing?.copy(watchStatus = status.name, updatedAt = System.currentTimeMillis())
                ?: WatchItemEntity(mediaId = mediaId, watchStatus = status.name)
        )
    }

    suspend fun toggleFavorite(mediaId: String) {
        val existing = watchItemDao.getWatchItem(mediaId)
        watchItemDao.insertOrUpdate(
            existing?.copy(isFavorite = !existing.isFavorite, updatedAt = System.currentTimeMillis())
                ?: WatchItemEntity(
                    mediaId = mediaId,
                    watchStatus = WatchStatus.NONE.name,
                    isFavorite = true
                )
        )
    }

    suspend fun saveRating(mediaId: String, rating: Float, notes: String = "") {
        val existing = watchItemDao.getWatchItem(mediaId)
        watchItemDao.insertOrUpdate(
            existing?.copy(
                userRating = rating,
                userNotes = if (notes.isNotEmpty()) notes else existing.userNotes,
                updatedAt = System.currentTimeMillis()
            ) ?: WatchItemEntity(
                mediaId = mediaId,
                watchStatus = WatchStatus.WATCHED.name,
                userRating = rating,
                userNotes = notes
            )
        )
    }

    suspend fun removeWatchItem(mediaId: String) {
        watchItemDao.delete(mediaId)
        if (sessionStore.cachedToken != null) {
            runCatching { api.deleteWatchItem(mediaId) }
        }
    }

    /**
     * Two-way watchlist reconciliation.
     *
     * Pushes every local row and replaces the local table with whatever the server
     * returns. The server resolves conflicts by `updatedAt` (last write wins), so
     * this is safe to call repeatedly and after a period offline.
     */
    suspend fun pushLocalWatchlist(): Result<Int> {
        if (sessionStore.cachedToken == null) {
            return Result.failure(IllegalStateException("Not signed in"))
        }
        return runCatching {
            val local = watchItemDao.getAllWatchItemsOnce()
            val response = api.sync(SyncRequest(local.map { it.toDto() }))
            watchItemDao.replaceAll(response.items.map { it.toEntity() })
            response.applied
        }.mapError()
    }

    // ----------------------------------------------- derived / recommendations

    /**
     * Local recommendation fallback.
     *
     * The server ranks this too (GET /recommendations), but that needs a session
     * and a connection; this keeps the Home rail populated offline.
     */
    fun getRecommendations(watchItems: List<WatchItemEntity>): List<MediaItem> {
        val media = snapshot.media
        val engagedIds = watchItems
            .filter {
                it.watchStatus == WatchStatus.WATCHED.name ||
                    it.watchStatus == WatchStatus.WATCHING.name ||
                    it.isFavorite
            }
            .map { it.mediaId }
            .toSet()

        if (engagedIds.isEmpty()) return media.sortedByDescending { it.rating }.take(6)

        val engaged = media.filter { it.id in engagedIds }
        val universeWeight = engaged.groupingBy { it.universe }.eachCount()
        val genreWeight = engaged.flatMap { it.genres }.groupingBy { it }.eachCount()

        return media
            .filter { it.id !in engagedIds }
            .sortedByDescending { item ->
                var score = item.rating
                score += (universeWeight[item.universe] ?: 0) * 1.5
                score += item.genres.count { it in genreWeight } * 0.8
                if (item.isTrending) score += 0.4
                score
            }
            .take(6)
    }

    fun getTimelineNodes(
        universeFilter: UniverseType?,
        isChronologicalStoryOrder: Boolean
    ): List<TimelineNode> {
        val items = snapshot.media.let { all ->
            if (universeFilter != null) all.filter { it.universe == universeFilter } else all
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
                storyYearText = if (item.timelineYear < 2000) {
                    "Year ${item.timelineYear}"
                } else {
                    "${item.timelineYear} A.D."
                },
                universe = item.universe,
                phase = item.phaseOrEra,
                type = item.type,
                rating = item.rating,
                durationOrSeasons = if (item.type == MediaType.MOVIE || item.type == MediaType.ANIMATED_MOVIE) {
                    "${item.durationMinutes}m"
                } else {
                    "${item.seasonsCount} Season(s)"
                },
                keyEventDescription = item.tagLine.ifEmpty { item.overview.take(80) + "..." }
            )
        }
    }

    fun calculateAchievements(
        watchItems: List<WatchItemEntity>,
        exploredCharacterCount: Int,
        exploredTimeline: Boolean
    ): List<AchievementBadge> {
        val engaged = watchItems.filter {
            it.watchStatus != WatchStatus.NONE.name || it.isFavorite
        }
        val watchedCount = watchItems.count { it.watchStatus == WatchStatus.WATCHED.name }
        val ratedCount = watchItems.count { it.userRating > 0f }

        fun countByUniverse(vararg universes: UniverseType) = engaged.count { entity ->
            getMediaById(entity.mediaId)?.universe in universes
        }

        fun countByType(vararg types: MediaType) = engaged.count { entity ->
            getMediaById(entity.mediaId)?.type in types
        }

        fun badge(
            id: String,
            title: String,
            description: String,
            icon: String,
            required: Int,
            current: Int
        ) = AchievementBadge(
            id = id,
            title = title,
            description = description,
            iconName = icon,
            requiredCount = required,
            currentCount = current.coerceAtMost(required),
            isUnlocked = current >= required
        )

        return listOf(
            badge(
                "origin_story", "Origin Story Expert",
                "Explore 5 superhero origin biographies.", "AutoAwesome", 5,
                exploredCharacterCount
            ),
            badge(
                "marvel_explorer", "Marvel Explorer",
                "Track 3 Marvel Cinematic Universe titles.", "Shield", 3,
                countByUniverse(UniverseType.MCU)
            ),
            badge(
                "dc_explorer", "DC Explorer",
                "Track or rate 3 DC Universe titles.", "FlashOn", 3,
                countByUniverse(UniverseType.DCU, UniverseType.ANIMATED_DC)
            ),
            badge(
                "animation_master", "Animation Master",
                "Discover 2 superhero animated masterpieces.", "Movie", 2,
                countByType(MediaType.ANIMATED_MOVIE, MediaType.ANIMATED_SERIES)
            ),
            badge(
                "critic", "Resident Critic",
                "Rate 4 titles you have finished.", "RateReview", 4, ratedCount
            ),
            badge(
                "superhero_historian", "Superhero Historian",
                "Explore the interactive chronological timeline.", "Timeline", 1,
                if (exploredTimeline) 1 else 0
            ),
            badge(
                "veteran_watcher", "Multiverse Veteran",
                "Mark 5 movies or shows as watched.", "Star", 5, watchedCount
            )
        )
    }
}

/** Turns transport exceptions into something worth showing a user. */
private fun Exception.friendlyMessage(): String = when (this) {
    is java.net.UnknownHostException -> "Can't reach the HeroVerse server."
    is java.net.SocketTimeoutException -> "Server took too long to respond."
    is java.net.ConnectException -> "Connection refused. Is the server running?"
    is retrofit2.HttpException -> "Server error (HTTP ${code()})."
    // The server answered but sent something this build can't read. Saying
    // "offline" here would send someone debugging their Wi-Fi instead of the API.
    is com.squareup.moshi.JsonDataException,
    is com.squareup.moshi.JsonEncodingException -> "Server sent unexpected data."
    else -> message ?: "Unknown network error."
}

private fun <T> Result<T>.mapError(): Result<T> = fold(
    onSuccess = { Result.success(it) },
    onFailure = { throwable ->
        val message = (throwable as? Exception)?.friendlyMessage() ?: "Unexpected error."
        Result.failure(RuntimeException(message, throwable))
    }
)
