package com.example.data.model

enum class MediaType(val displayName: String) {
    MOVIE("Movie"),
    TV_SHOW("TV Show"),
    ANIMATED_MOVIE("Animated Movie"),
    ANIMATED_SERIES("Animated Series")
}

enum class UniverseType(val id: String, val displayName: String, val shortName: String) {
    MCU("mcu", "Marvel Cinematic Universe", "MCU"),
    DCU("dcu", "DC Universe", "DCU"),
    SPIDER_VERSE("spider_verse", "Spider-Verse Multiverse", "Spider-Verse"),
    X_MEN("x_men", "X-Men Universe", "X-Men"),
    ANIMATED_DC("dc_animated", "DC Animated Universe", "DCAU"),
    ANIMATED_MARVEL("marvel_animated", "Marvel Animated Universe", "Marvel Anim"),
    THE_BOYS("the_boys", "The Boys Universe", "The Boys"),
    INVINCIBLE("invincible", "Invincible Universe", "Invincible")
}

enum class Alignment(val displayName: String) {
    HERO("Superhero"),
    VILLAIN("Supervillain"),
    ANTI_HERO("Anti-Hero")
}

enum class WatchStatus(val displayName: String) {
    NONE("Not in list"),
    PLAN_TO_WATCH("Plan to Watch"),
    WANT_TO_WATCH("Want to Watch"),
    WATCHING("Watching"),
    WATCHED("Watched")
}

data class CastMember(
    val actorName: String,
    val characterName: String,
    val roleType: String = "Main Cast"
)

data class EpisodeItem(
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val runtimeMinutes: Int,
    val airDate: String,
    val rating: Double,
    val synopsis: String
)

data class MediaItem(
    val id: String,
    val title: String,
    val tagLine: String = "",
    val overview: String,
    val releaseYear: Int,
    val releaseDate: String,
    val rating: Double,
    val votesCount: String = "124K",
    val durationMinutes: Int,
    val genres: List<String>,
    val type: MediaType,
    val universe: UniverseType,
    val characterIds: List<String>,
    val villainIds: List<String> = emptyList(),
    val teamIds: List<String> = emptyList(),
    val cast: List<CastMember>,
    val trailerTitle: String,
    val trailerDuration: String = "2:30",
    val trailerUrl: String = "",
    val timelineYear: Int,
    val storyOrderNumber: Int,
    val releaseOrderNumber: Int,
    val phaseOrEra: String = "Phase 1",
    val seasonsCount: Int = 1,
    val episodesCount: Int = 1,
    val episodes: List<EpisodeItem> = emptyList(),
    val isUpcoming: Boolean = false,
    val isTrending: Boolean = false,
    val isFeaturedHero: Boolean = false,
    val backdropResId: Int? = null,
    val posterColorSeed: Long = 0xFF1E293B,
    val director: String = "Marvel Studios / DC Studios",
    val studio: String = "Marvel Studios",
    val boxOffice: String = "$1.2B Worldwide",
    val ageRating: String = "PG-13",
    /** Remote key art. Empty for bundled titles, which fall back to [backdropResId]. */
    val posterUrl: String = "",
    val backdropUrl: String = "",
    /** Portrait key art for featured placements; falls back to [backdropUrl]. */
    val heroUrl: String = ""
)

data class HeroCharacter(
    val id: String,
    val name: String,
    val realName: String,
    val aliases: List<String>,
    val universe: UniverseType,
    val alignment: Alignment,
    val popularityScore: Int, // 1 - 100
    val firstAppearance: String,
    val biography: String,
    val powers: List<String>,
    val powerLevel: Int, // 1 - 100
    val weaponsAndGear: List<String> = emptyList(),
    val affiliations: List<String> = emptyList(),
    val enemies: List<String> = emptyList(),
    val allies: List<String> = emptyList(),
    val comicOrigin: String = "",
    val featuredMediaIds: List<String> = emptyList(),
    val quote: String = "",
    val accentColor: Long = 0xFF00E5FF,
    val creators: String = "Comic Creators",
    val equipment: List<String> = emptyList(),
    /** Remote portrait. Empty for bundled characters, which fall back to [accentColor]. */
    val portraitUrl: String = ""
)

data class SuperTeam(
    val id: String,
    val name: String,
    val universe: UniverseType,
    val leader: String,
    val headquarters: String,
    val firstAppearance: String,
    val description: String,
    val memberCharacterIds: List<String> = emptyList(),
    val keyMembers: List<String> = emptyList(),
    val featuredMediaIds: List<String> = emptyList(),
    val motto: String = ""
)

data class SuperUniverse(
    val id: String,
    val name: String,
    val code: UniverseType,
    val tagLine: String,
    val description: String,
    val debutYear: Int,
    val keyCharacterIds: List<String>,
    val totalMoviesCount: Int,
    val totalShowsCount: Int,
    val timelineType: String = "Multiverse & Linear"
)

data class TimelineNode(
    val mediaId: String,
    val title: String,
    val releaseYear: Int,
    val storyYearText: String,
    val universe: UniverseType,
    val phase: String,
    val type: MediaType,
    val rating: Double,
    val durationOrSeasons: String,
    val keyEventDescription: String
)

data class AchievementBadge(
    val id: String,
    val title: String,
    val description: String,
    val iconName: String,
    val requiredCount: Int,
    val currentCount: Int,
    val isUnlocked: Boolean
)
