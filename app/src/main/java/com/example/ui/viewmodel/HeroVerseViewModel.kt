package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.dataset.HeroUniverseData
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
import com.example.data.repository.HeroVerseRepository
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

class HeroVerseViewModel(
    private val repository: HeroVerseRepository
) : ViewModel() {

    val allMedia: List<MediaItem> = repository.getAllMedia()
    val allCharacters: List<HeroCharacter> = repository.getAllCharacters()
    val allTeams: List<SuperTeam> = repository.getAllTeams()
    val allUniverses: List<SuperUniverse> = repository.getAllUniverses()

    // Watch items flow from Room DB
    val watchItems: StateFlow<List<WatchItemEntity>> = repository.allWatchItemsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active modaled media
    private val _activeTrailerMedia = MutableStateFlow<MediaItem?>(null)
    val activeTrailerMedia = _activeTrailerMedia.asStateFlow()

    private val _activeRatingMedia = MutableStateFlow<MediaItem?>(null)
    val activeRatingMedia = _activeRatingMedia.asStateFlow()

    // Search and filters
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

    // Timeline state
    private val _timelineChronological = MutableStateFlow(true)
    val timelineChronological = _timelineChronological.asStateFlow()

    private val _timelineUniverseFilter = MutableStateFlow<UniverseType?>(null)
    val timelineUniverseFilter = _timelineUniverseFilter.asStateFlow()

    // Saved/Watchlist tab filter
    private val _watchlistFilter = MutableStateFlow<WatchStatus?>(null)
    val watchlistFilter = _watchlistFilter.asStateFlow()

    private val _onlyFavorites = MutableStateFlow(false)
    val onlyFavorites = _onlyFavorites.asStateFlow()

    // Tracking history exploration
    private val _exploredCharactersCount = MutableStateFlow(3)
    private val _exploredTimeline = MutableStateFlow(false)

    // Dynamic Filtered Media Stream
    val filteredMedia: StateFlow<List<MediaItem>> = combine(
        _searchQuery,
        _selectedUniverseFilter,
        _selectedMediaTypeFilter,
        _selectedGenreFilter
    ) { query, universe, mediaType, genre ->
        allMedia.filter { item ->
            val matchesQuery = query.isEmpty() ||
                    item.title.contains(query, ignoreCase = true) ||
                    item.overview.contains(query, ignoreCase = true) ||
                    item.cast.any { it.characterName.contains(query, ignoreCase = true) || it.actorName.contains(query, ignoreCase = true) }

            val matchesUniverse = universe == null || item.universe == universe
            val matchesType = mediaType == null || item.type == mediaType
            val matchesGenre = genre == null || item.genres.contains(genre)

            matchesQuery && matchesUniverse && matchesType && matchesGenre
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), allMedia)

    // Dynamic Filtered Characters
    val filteredCharacters: StateFlow<List<HeroCharacter>> = combine(
        _searchQuery,
        _characterAlignmentFilter,
        _selectedUniverseFilter
    ) { query, alignment, universe ->
        allCharacters.filter { char ->
            val matchesQuery = query.isEmpty() ||
                    char.name.contains(query, ignoreCase = true) ||
                    char.realName.contains(query, ignoreCase = true) ||
                    char.powers.any { it.contains(query, ignoreCase = true) }

            val matchesAlignment = alignment == null || char.alignment == alignment
            val matchesUniverse = universe == null || char.universe == universe

            matchesQuery && matchesAlignment && matchesUniverse
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), allCharacters)

    // User Stats Derived Flow
    val userStats: StateFlow<UserStats> = watchItems.combine(_exploredCharactersCount) { items, _ ->
        var movieCount = 0
        var showCount = 0
        var minutes = 0
        val universeCounts = mutableMapOf<String, Int>()

        items.forEach { entity ->
            val media = allMedia.find { it.id == entity.mediaId }
            if (media != null) {
                if (entity.watchStatus == WatchStatus.WATCHED.name) {
                    if (media.type == MediaType.MOVIE || media.type == MediaType.ANIMATED_MOVIE) {
                        movieCount++
                        minutes += media.durationMinutes
                    } else {
                        showCount++
                        minutes += (media.episodesCount * 45)
                    }
                    val uName = media.universe.displayName
                    universeCounts[uName] = (universeCounts[uName] ?: 0) + 1
                }
            }
        }

        val topUniverse = universeCounts.maxByOrNull { it.value }?.key ?: "Marvel Cinematic Universe"

        UserStats(
            moviesWatched = movieCount,
            showsWatched = showCount,
            totalHoursWatched = (minutes / 60).coerceAtLeast(0),
            favoriteUniverse = topUniverse,
            completedWatchlistCount = movieCount + showCount,
            totalTrackedCount = items.count { it.watchStatus != WatchStatus.NONE.name || it.isFavorite }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserStats())

    // Dynamic Achievements
    val achievements: StateFlow<List<AchievementBadge>> = combine(
        watchItems,
        _exploredCharactersCount,
        _exploredTimeline
    ) { items, exploredCount, timelineExp ->
        repository.calculateAchievements(items, exploredCount, timelineExp)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Recommendations Derived Flow
    val recommendations: StateFlow<List<MediaItem>> = watchItems.combine(_searchQuery) { items, _ ->
        repository.getRecommendations(items)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), allMedia.take(6))

    // Actions
    fun setWatchStatus(mediaId: String, status: WatchStatus) {
        viewModelScope.launch {
            repository.setWatchStatus(mediaId, status)
        }
    }

    fun toggleFavorite(mediaId: String) {
        viewModelScope.launch {
            repository.toggleFavorite(mediaId)
        }
    }

    fun saveRating(mediaId: String, rating: Float, notes: String = "") {
        viewModelScope.launch {
            repository.saveRating(mediaId, rating, notes)
        }
    }

    fun removeWatchItem(mediaId: String) {
        viewModelScope.launch {
            repository.removeWatchItem(mediaId)
        }
    }

    fun showTrailer(media: MediaItem) {
        _activeTrailerMedia.value = media
    }

    fun hideTrailer() {
        _activeTrailerMedia.value = null
    }

    fun showRating(media: MediaItem) {
        _activeRatingMedia.value = media
    }

    fun hideRating() {
        _activeRatingMedia.value = null
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun setUniverseFilter(universe: UniverseType?) {
        _selectedUniverseFilter.value = if (_selectedUniverseFilter.value == universe) null else universe
    }

    fun setMediaTypeFilter(type: MediaType?) {
        _selectedMediaTypeFilter.value = if (_selectedMediaTypeFilter.value == type) null else type
    }

    fun setGenreFilter(genre: String?) {
        _selectedGenreFilter.value = if (_selectedGenreFilter.value == genre) null else genre
    }

    fun setCharacterAlignmentFilter(alignment: Alignment?) {
        _characterAlignmentFilter.value = if (_characterAlignmentFilter.value == alignment) null else alignment
    }

    fun toggleTimelineOrder() {
        _timelineChronological.value = !_timelineChronological.value
        _exploredTimeline.value = true
    }

    fun setTimelineUniverseFilter(universe: UniverseType?) {
        _timelineUniverseFilter.value = if (_timelineUniverseFilter.value == universe) null else universe
        _exploredTimeline.value = true
    }

    fun setWatchlistFilter(status: WatchStatus?) {
        _watchlistFilter.value = status
    }

    fun toggleOnlyFavorites() {
        _onlyFavorites.value = !_onlyFavorites.value
    }

    fun markCharacterExplored() {
        _exploredCharactersCount.value += 1
    }

    fun getTimelineNodes(): List<TimelineNode> {
        return repository.getTimelineNodes(
            universeFilter = _timelineUniverseFilter.value,
            isChronologicalStoryOrder = _timelineChronological.value
        )
    }
}
