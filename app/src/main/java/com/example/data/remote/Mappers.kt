package com.example.data.remote

import com.example.data.local.WatchItemEntity
import com.example.data.model.AchievementBadge
import com.example.data.model.Alignment
import com.example.data.model.CastMember
import com.example.data.model.EpisodeItem
import com.example.data.model.HeroCharacter
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.SuperTeam
import com.example.data.model.SuperUniverse
import com.example.data.model.UniverseType

/**
 * DTO to domain mapping.
 *
 * Enum lookups fall back to a sensible default rather than throwing, so a title
 * in a universe this build does not know about still renders instead of taking
 * the whole catalog down.
 */

private fun universeOf(raw: String): UniverseType =
    UniverseType.entries.firstOrNull { it.name == raw || it.id == raw } ?: UniverseType.MCU

private fun mediaTypeOf(raw: String): MediaType =
    MediaType.entries.firstOrNull { it.name == raw } ?: MediaType.MOVIE

private fun alignmentOf(raw: String): Alignment =
    Alignment.entries.firstOrNull { it.name == raw } ?: Alignment.HERO

fun MediaDto.toDomain(): MediaItem = MediaItem(
    id = id,
    title = title,
    tagLine = tagLine,
    overview = overview,
    releaseYear = releaseYear,
    releaseDate = releaseDate,
    rating = rating,
    votesCount = votesCount,
    durationMinutes = durationMinutes,
    genres = genres,
    type = mediaTypeOf(type),
    universe = universeOf(universe),
    characterIds = characterIds,
    villainIds = villainIds,
    teamIds = teamIds,
    cast = cast.map { CastMember(it.actorName, it.characterName, it.roleType) },
    trailerTitle = trailerTitle,
    trailerDuration = trailerDuration,
    trailerUrl = trailerUrl,
    timelineYear = timelineYear,
    storyOrderNumber = storyOrderNumber,
    releaseOrderNumber = releaseOrderNumber,
    phaseOrEra = phaseOrEra,
    seasonsCount = seasonsCount,
    episodesCount = episodesCount,
    episodes = episodes.map {
        EpisodeItem(
            seasonNumber = it.seasonNumber,
            episodeNumber = it.episodeNumber,
            title = it.title,
            runtimeMinutes = it.runtimeMinutes,
            airDate = it.airDate,
            rating = it.rating,
            synopsis = it.synopsis
        )
    },
    isUpcoming = isUpcoming,
    isTrending = isTrending,
    isFeaturedHero = isFeaturedHero,
    // Remote titles have no bundled drawable; artwork comes from posterUrl.
    backdropResId = null,
    posterColorSeed = posterColorSeed,
    director = director,
    studio = studio,
    boxOffice = boxOffice,
    ageRating = ageRating,
    posterUrl = posterUrl,
    backdropUrl = backdropUrl,
    heroUrl = heroUrl
)

fun CharacterDto.toDomain(): HeroCharacter = HeroCharacter(
    id = id,
    name = name,
    realName = realName,
    aliases = aliases,
    universe = universeOf(universe),
    alignment = alignmentOf(alignment),
    popularityScore = popularityScore,
    firstAppearance = firstAppearance,
    biography = biography,
    powers = powers,
    powerLevel = powerLevel,
    weaponsAndGear = weaponsAndGear,
    affiliations = affiliations,
    enemies = enemies,
    allies = allies,
    comicOrigin = comicOrigin,
    featuredMediaIds = featuredMediaIds,
    quote = quote,
    accentColor = accentColor,
    creators = creators,
    equipment = equipment,
    portraitUrl = portraitUrl
)

fun TeamDto.toDomain(): SuperTeam = SuperTeam(
    id = id,
    name = name,
    universe = universeOf(universe),
    leader = leader,
    headquarters = headquarters,
    firstAppearance = firstAppearance,
    description = description,
    memberCharacterIds = memberCharacterIds,
    keyMembers = keyMembers,
    featuredMediaIds = featuredMediaIds,
    motto = motto
)

fun UniverseDto.toDomain(): SuperUniverse = SuperUniverse(
    id = id,
    name = name,
    code = universeOf(code),
    tagLine = tagLine,
    description = description,
    debutYear = debutYear,
    keyCharacterIds = keyCharacterIds,
    totalMoviesCount = totalMoviesCount,
    totalShowsCount = totalShowsCount,
    timelineType = timelineType
)

fun AchievementDto.toDomain(): AchievementBadge = AchievementBadge(
    id = id,
    title = title,
    description = description,
    iconName = iconName,
    requiredCount = requiredCount,
    currentCount = currentCount,
    isUnlocked = isUnlocked
)

fun WatchItemDto.toEntity(): WatchItemEntity = WatchItemEntity(
    mediaId = mediaId,
    watchStatus = watchStatus,
    isFavorite = isFavorite,
    userRating = userRating,
    progressPercent = progressPercent,
    userNotes = userNotes,
    updatedAt = updatedAt
)

fun WatchItemEntity.toDto(): WatchItemDto = WatchItemDto(
    mediaId = mediaId,
    watchStatus = watchStatus,
    isFavorite = isFavorite,
    userRating = userRating,
    progressPercent = progressPercent,
    userNotes = userNotes,
    updatedAt = updatedAt
)
