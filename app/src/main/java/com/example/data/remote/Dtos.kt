package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Wire models for the HeroVerse API.
 *
 * These are deliberately separate from the domain models in
 * [com.example.data.model]: the server can add fields or rename things without
 * forcing a change to the UI layer, and every field here is nullable-with-default
 * so a partial or older server response degrades instead of throwing.
 */

@JsonClass(generateAdapter = true)
data class HealthDto(
    val status: String = "",
    val catalogVersion: String = ""
)

@JsonClass(generateAdapter = true)
data class BootstrapDto(
    val catalogVersion: String = "",
    val universes: List<UniverseDto> = emptyList(),
    val teams: List<TeamDto> = emptyList(),
    val characters: List<CharacterDto> = emptyList(),
    val media: List<MediaDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class UniverseDto(
    val id: String,
    val name: String = "",
    val code: String = "MCU",
    val tagLine: String = "",
    val description: String = "",
    val debutYear: Int = 0,
    val keyCharacterIds: List<String> = emptyList(),
    val totalMoviesCount: Int = 0,
    val totalShowsCount: Int = 0,
    val timelineType: String = ""
)

@JsonClass(generateAdapter = true)
data class TeamDto(
    val id: String,
    val name: String = "",
    val universe: String = "MCU",
    val leader: String = "",
    val headquarters: String = "",
    val firstAppearance: String = "",
    val description: String = "",
    val memberCharacterIds: List<String> = emptyList(),
    val keyMembers: List<String> = emptyList(),
    val featuredMediaIds: List<String> = emptyList(),
    val motto: String = ""
)

@JsonClass(generateAdapter = true)
data class CharacterDto(
    val id: String,
    val name: String = "",
    val realName: String = "",
    val aliases: List<String> = emptyList(),
    val universe: String = "MCU",
    val alignment: String = "HERO",
    val popularityScore: Int = 0,
    val firstAppearance: String = "",
    val biography: String = "",
    val powers: List<String> = emptyList(),
    val powerLevel: Int = 0,
    val weaponsAndGear: List<String> = emptyList(),
    val affiliations: List<String> = emptyList(),
    val enemies: List<String> = emptyList(),
    val allies: List<String> = emptyList(),
    val comicOrigin: String = "",
    val featuredMediaIds: List<String> = emptyList(),
    val quote: String = "",
    val accentColor: Long = 0xFF22D3EE,
    val creators: String = "",
    val equipment: List<String> = emptyList(),
    val portraitUrl: String = ""
)

@JsonClass(generateAdapter = true)
data class CastMemberDto(
    val actorName: String = "",
    val characterName: String = "",
    val roleType: String = "Main Cast"
)

@JsonClass(generateAdapter = true)
data class EpisodeDto(
    val seasonNumber: Int = 1,
    val episodeNumber: Int = 1,
    val title: String = "",
    val runtimeMinutes: Int = 0,
    val airDate: String = "",
    val rating: Double = 0.0,
    val synopsis: String = ""
)

@JsonClass(generateAdapter = true)
data class MediaDto(
    val id: String,
    val title: String = "",
    val tagLine: String = "",
    val overview: String = "",
    val releaseYear: Int = 0,
    val releaseDate: String = "",
    val rating: Double = 0.0,
    val votesCount: String = "",
    val durationMinutes: Int = 0,
    val genres: List<String> = emptyList(),
    val type: String = "MOVIE",
    val universe: String = "MCU",
    val characterIds: List<String> = emptyList(),
    val villainIds: List<String> = emptyList(),
    val teamIds: List<String> = emptyList(),
    val cast: List<CastMemberDto> = emptyList(),
    val episodes: List<EpisodeDto> = emptyList(),
    val trailerTitle: String = "",
    val trailerDuration: String = "2:30",
    val trailerUrl: String = "",
    val timelineYear: Int = 0,
    val storyOrderNumber: Int = 0,
    val releaseOrderNumber: Int = 0,
    val phaseOrEra: String = "",
    val seasonsCount: Int = 1,
    val episodesCount: Int = 1,
    val isUpcoming: Boolean = false,
    val isTrending: Boolean = false,
    val isFeaturedHero: Boolean = false,
    val posterColorSeed: Long = 0xFF1E293B,
    val director: String = "",
    val studio: String = "",
    val boxOffice: String = "",
    val ageRating: String = "PG-13",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val heroUrl: String = "",
    val matchScore: Double = 0.0
)

// --- Auth --------------------------------------------------------------------

@JsonClass(generateAdapter = true)
data class RegisterRequest(
    val email: String,
    val password: String,
    val displayName: String
)

@JsonClass(generateAdapter = true)
data class LoginRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class UserDto(
    val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val createdAt: Long = 0L
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    val token: String = "",
    val user: UserDto = UserDto()
)

@JsonClass(generateAdapter = true)
data class MeResponse(val user: UserDto = UserDto())

@JsonClass(generateAdapter = true)
data class ApiError(
    val error: String = "unknown",
    val message: String = "Something went wrong."
)

// --- Watchlist ---------------------------------------------------------------

@JsonClass(generateAdapter = true)
data class WatchItemDto(
    val mediaId: String,
    val watchStatus: String = "NONE",
    val isFavorite: Boolean = false,
    val userRating: Float = 0f,
    val progressPercent: Int = 0,
    val userNotes: String = "",
    val updatedAt: Long = 0L
)

@JsonClass(generateAdapter = true)
data class SyncRequest(val items: List<WatchItemDto>)

@JsonClass(generateAdapter = true)
data class SyncResponse(
    val applied: Int = 0,
    val skipped: Int = 0,
    val syncedAt: Long = 0L,
    val items: List<WatchItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class WatchlistResponse(val items: List<WatchItemDto> = emptyList())

// --- Discovery ---------------------------------------------------------------

@JsonClass(generateAdapter = true)
data class MediaListResponse(val items: List<MediaDto> = emptyList())

@JsonClass(generateAdapter = true)
data class SearchResponse(
    val query: String = "",
    val media: List<MediaDto> = emptyList(),
    val characters: List<CharacterDto> = emptyList(),
    val teams: List<TeamDto> = emptyList(),
    val totalCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class RecommendationsResponse(
    val reason: String = "top_rated",
    val basedOn: List<String> = emptyList(),
    val items: List<MediaDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class StatsResponse(
    val moviesWatched: Int = 0,
    val showsWatched: Int = 0,
    val totalHoursWatched: Int = 0,
    val totalMinutesWatched: Int = 0,
    @Json(name = "favoriteUniverse") val favouriteUniverse: String = "MCU",
    val completedWatchlistCount: Int = 0,
    val totalTrackedCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class AchievementDto(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val iconName: String = "Star",
    val requiredCount: Int = 1,
    val currentCount: Int = 0,
    val isUnlocked: Boolean = false
)

@JsonClass(generateAdapter = true)
data class AchievementsResponse(val items: List<AchievementDto> = emptyList())
