package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.WatchItemEntity
import com.example.data.model.AchievementBadge
import com.example.data.model.Alignment
import com.example.data.model.HeroCharacter
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.SuperTeam
import com.example.data.model.SuperUniverse
import com.example.data.model.TimelineNode
import com.example.data.model.UniverseType
import com.example.data.model.WatchStatus
import com.example.data.prefs.Session
import com.example.data.repository.Catalog
import com.example.data.repository.HeroVerseRepository
import com.example.data.repository.SyncState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UserStats(
    val moviesWatched: Int = 0,
    val showsWatched: Int = 0,
    val totalHoursWatched: Int = 0,
    val favoriteUniverse: String = "MCU",
    val completedWatchlistCount: Int = 0,
    val totalTrackedCount: Int = 0
)

/** Transient result of a sign-in or sign-up attempt, consumed by the auth sheet. */
sealed interface AuthUiState {
    data object Idle : AuthUiState
    data object Submitting : AuthUiState
    data class Error(val message: String) : AuthUiState
    data class Success(val displayName: String) : AuthUiState
}

class HeroVerseViewModel(
    private val repository: HeroVerseRepository
) : ViewModel() {

    /**
     * The catalog is a flow now, not a snapshot: it starts on the bundled dataset
     * and swaps to cached, then server data as those arrive. Screens collect it so
     * they re-render when the real catalog lands.
     */
    val catalog: StateFlow<Catalog> = repository.catalog

    val syncState: StateFlow<SyncState> = repository.syncState

    val session: StateFlow<Session?> = repository.sessionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _authUiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val authUiState = _authUiState.asStateFlow()

    val allMedia: List<MediaItem> get() = catalog.value.media
    val allCharacters: List<HeroCharacter> get() = catalog.value.characters
    val allTeams: List<SuperTeam> get() = catalog.value.teams
    val allUniverses: List<SuperUniverse> get() = catalog.value.universes

    val watchItems: StateFlow<List<WatchItemEntity>> = repository.allWatchItemsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _activeTrailerMedia = MutableStateFlow<MediaItem?>(null)
    val activeTrailerMedia = _activeTrailerMedia.asStateFlow()

    private val _activeRatingMedia = MutableStateFlow<MediaItem?>(null)
    val activeRatingMedia = _activeRatingMedia.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedUniverseFilter = MutableStateFlow<UniverseType?>(null)
    val selectedUniverseFilter = _selectedUniverseFilter.asStateFlow()

    private val _selectedMediaTypeFilter = MutableStateFlow<MediaType?>(null)
    val selectedMediaTypeFilter = _selectedMediaTypeFilter.asStateFlow()

    private val _selectedGenreFilter = MutableStateFlow<String?>(null)
    val selectedGenreFilter = _selectedGenreFilter.asStateFlow()

    private val _characterAlignmentFilter = MutableStateFlow<Alignment?>(null)
    val characterAlignmentFilter = _characterAlignmentFilter.asStateFlow()

    private val _timelineChronological = MutableStateFlow(true)
    val timelineChronological = _timelineChronological.asStateFlow()

    private val _timelineUniverseFilter = MutableStateFlow<UniverseType?>(null)
    val timelineUniverseFilter = _timelineUniverseFilter.asStateFlow()

    private val _watchlistFilter = MutableStateFlow<WatchStatus?>(null)
    val watchlistFilter = _watchlistFilter.asStateFlow()

    private val _onlyFavorites = MutableStateFlow(false)
    val onlyFavorites = _onlyFavorites.asStateFlow()

    private val _exploredCharactersCount = MutableStateFlow(0)
    private val _exploredTimeline = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            repository.loadCachedCatalog()
            repository.refreshCatalog()
            // A signed-in user returning to the app gets their cloud state merged in.
            if (session.value != null) repository.pushLocalWatchlist()
        }
    }

    // ------------------------------------------------------------- filtering

    val filteredMedia: StateFlow<List<MediaItem>> = combine(
        catalog,
        _searchQuery,
        _selectedUniverseFilter,
        _selectedMediaTypeFilter,
        _selectedGenreFilter
    ) { catalog, query, universe, mediaType, genre ->
        catalog.media.filter { item ->
            val matchesQuery = query.isEmpty() ||
                item.title.contains(query, ignoreCase = true) ||
                item.overview.contains(query, ignoreCase = true) ||
                item.cast.any {
                    it.characterName.contains(query, ignoreCase = true) ||
                        it.actorName.contains(query, ignoreCase = true)
                }

            matchesQuery &&
                (universe == null || item.universe == universe) &&
                (mediaType == null || item.type == mediaType) &&
                (genre == null || item.genres.contains(genre))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredCharacters: StateFlow<List<HeroCharacter>> = combine(
        catalog,
        _searchQuery,
        _characterAlignmentFilter,
        _selectedUniverseFilter
    ) { catalog, query, alignment, universe ->
        catalog.characters.filter { char ->
            val matchesQuery = query.isEmpty() ||
                char.name.contains(query, ignoreCase = true) ||
                char.realName.contains(query, ignoreCase = true) ||
                char.powers.any { it.contains(query, ignoreCase = true) }

            matchesQuery &&
                (alignment == null || char.alignment == alignment) &&
                (universe == null || char.universe == universe)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // --------------------------------------------------------------- derived

    val userStats: StateFlow<UserStats> = combine(watchItems, catalog) { items, catalog ->
        var movieCount = 0
        var showCount = 0
        var minutes = 0
        val universeCounts = mutableMapOf<String, Int>()

        items.forEach { entity ->
            val media = catalog.media.find { it.id == entity.mediaId } ?: return@forEach
            if (entity.watchStatus != WatchStatus.WATCHED.name) return@forEach

            if (media.type == MediaType.MOVIE || media.type == MediaType.ANIMATED_MOVIE) {
                movieCount++
                minutes += media.durationMinutes
            } else {
                showCount++
                minutes += media.episodesCount * 45
            }
            val name = media.universe.displayName
            universeCounts[name] = (universeCounts[name] ?: 0) + 1
        }

        UserStats(
            moviesWatched = movieCount,
            showsWatched = showCount,
            totalHoursWatched = (minutes / 60).coerceAtLeast(0),
            favoriteUniverse = universeCounts.maxByOrNull { it.value }?.key
                ?: "Marvel Cinematic Universe",
            completedWatchlistCount = movieCount + showCount,
            totalTrackedCount = items.count {
                it.watchStatus != WatchStatus.NONE.name || it.isFavorite
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserStats())

    val achievements: StateFlow<List<AchievementBadge>> = combine(
        watchItems,
        _exploredCharactersCount,
        _exploredTimeline,
        catalog
    ) { items, exploredCount, timelineExplored, _ ->
        repository.calculateAchievements(items, exploredCount, timelineExplored)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recommendations: StateFlow<List<MediaItem>> = combine(watchItems, catalog) { items, _ ->
        repository.getRecommendations(items)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // --------------------------------------------------------------- actions

    fun setWatchStatus(mediaId: String, status: WatchStatus) = viewModelScope.launch {
        repository.setWatchStatus(mediaId, status)
        syncIfSignedIn()
    }

    fun toggleFavorite(mediaId: String) = viewModelScope.launch {
        repository.toggleFavorite(mediaId)
        syncIfSignedIn()
    }

    fun saveRating(mediaId: String, rating: Float, notes: String = "") = viewModelScope.launch {
        repository.saveRating(mediaId, rating, notes)
        syncIfSignedIn()
    }

    fun removeWatchItem(mediaId: String) = viewModelScope.launch {
        repository.removeWatchItem(mediaId)
    }

    /** Best-effort push. Failure is fine: the next successful sync will carry it. */
    private suspend fun syncIfSignedIn() {
        if (session.value != null) repository.pushLocalWatchlist()
    }

    fun refresh() = viewModelScope.launch {
        repository.refreshCatalog(force = true)
        syncIfSignedIn()
    }

    // ------------------------------------------------------------------ auth

    fun register(email: String, password: String, displayName: String) = viewModelScope.launch {
        _authUiState.value = AuthUiState.Submitting
        _authUiState.value = repository.register(email, password, displayName).fold(
            onSuccess = { AuthUiState.Success(it.displayName) },
            onFailure = { AuthUiState.Error(it.message ?: "Sign up failed.") }
        )
    }

    fun login(email: String, password: String) = viewModelScope.launch {
        _authUiState.value = AuthUiState.Submitting
        _authUiState.value = repository.login(email, password).fold(
            onSuccess = { AuthUiState.Success(it.displayName) },
            onFailure = { AuthUiState.Error(it.message ?: "Sign in failed.") }
        )
    }

    fun logout() = viewModelScope.launch {
        repository.logout()
        _authUiState.value = AuthUiState.Idle
    }

    fun dismissAuthState() {
        _authUiState.value = AuthUiState.Idle
    }

    // ----------------------------------------------------------- ui plumbing

    fun showTrailer(media: MediaItem) { _activeTrailerMedia.value = media }
    fun hideTrailer() { _activeTrailerMedia.value = null }
    fun showRating(media: MediaItem) { _activeRatingMedia.value = media }
    fun hideRating() { _activeRatingMedia.value = null }

    fun onSearchQueryChange(query: String) { _searchQuery.value = query }

    fun setUniverseFilter(universe: UniverseType?) {
        _selectedUniverseFilter.value =
            if (_selectedUniverseFilter.value == universe) null else universe
    }

    fun setMediaTypeFilter(type: MediaType?) {
        _selectedMediaTypeFilter.value =
            if (_selectedMediaTypeFilter.value == type) null else type
    }

    fun setGenreFilter(genre: String?) {
        _selectedGenreFilter.value = if (_selectedGenreFilter.value == genre) null else genre
    }

    fun setCharacterAlignmentFilter(alignment: Alignment?) {
        _characterAlignmentFilter.value =
            if (_characterAlignmentFilter.value == alignment) null else alignment
    }

    fun toggleTimelineOrder() {
        _timelineChronological.value = !_timelineChronological.value
        _exploredTimeline.value = true
    }

    fun setTimelineUniverseFilter(universe: UniverseType?) {
        _timelineUniverseFilter.value =
            if (_timelineUniverseFilter.value == universe) null else universe
        _exploredTimeline.value = true
    }

    fun setWatchlistFilter(status: WatchStatus?) { _watchlistFilter.value = status }

    fun toggleOnlyFavorites() { _onlyFavorites.value = !_onlyFavorites.value }

    fun markCharacterExplored() { _exploredCharactersCount.value += 1 }

    fun getTimelineNodes(): List<TimelineNode> = repository.getTimelineNodes(
        universeFilter = _timelineUniverseFilter.value,
        isChronologicalStoryOrder = _timelineChronological.value
    )

    // Convenience lookups used by detail screens.
    fun mediaById(id: String): MediaItem? = catalog.value.media.find { it.id == id }
    fun characterById(id: String): HeroCharacter? = catalog.value.characters.find { it.id == id }
    fun teamById(id: String): SuperTeam? = catalog.value.teams.find { it.id == id }
    fun universeById(id: String): SuperUniverse? =
        catalog.value.universes.find { it.id == id || it.code.id == id }
}
