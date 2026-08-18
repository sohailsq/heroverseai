package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.HeroCharacter
import com.example.data.model.MediaItem
import com.example.data.model.SuperUniverse
import com.example.data.model.WatchStatus
import com.example.ui.components.AccentMeter
import com.example.ui.components.CharacterPortrait
import com.example.ui.components.EmptyState
import com.example.ui.components.MediaHero
import com.example.ui.components.MediaCard
import com.example.ui.components.MetaChip
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.SecondaryActionButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatTile
import com.example.ui.components.WideMediaCard
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentPrimary
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.CardStrokeSubtle
import com.example.ui.theme.GlassWhite5
import com.example.ui.theme.SurfaceVariantDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.UniverseAccent
import com.example.ui.theme.accentFor
import com.example.ui.viewmodel.HeroVerseViewModel
import kotlin.math.absoluteValue

/**
 * Home.
 *
 * Restructured around a full-bleed cinematic pager instead of the old static
 * banner: the featured titles are the page's subject, and everything below is a
 * rail of secondary entry points. The whole screen re-tints to the accent of
 * whichever universe is on screen in the pager.
 */
@Composable
fun HomeScreen(
    viewModel: HeroVerseViewModel,
    onNavigateToMedia: (String) -> Unit,
    onNavigateToCharacter: (String) -> Unit,
    onNavigateToDiscover: () -> Unit,
    onNavigateToTimeline: () -> Unit,
    onRequestSignIn: () -> Unit
) {
    val catalog by viewModel.catalog.collectAsState()
    val watchItems by viewModel.watchItems.collectAsState()
    val recommendations by viewModel.recommendations.collectAsState()
    val stats by viewModel.userStats.collectAsState()
    val session by viewModel.session.collectAsState()

    val allMedia = catalog.media
    val allCharacters = catalog.characters

    val featured = remember(allMedia) {
        allMedia.filter { it.isFeaturedHero || it.isTrending }
            .ifEmpty { allMedia }
            .take(5)
    }

    val pagerState = rememberPagerState(pageCount = { featured.size.coerceAtLeast(1) })
    val activeUniverse = featured.getOrNull(pagerState.currentPage)?.universe

    val trending = remember(allMedia) {
        allMedia.filter { it.isTrending }.sortedByDescending { it.rating }
    }
    val continueWatching = remember(allMedia, watchItems) {
        watchItems
            .filter { it.watchStatus == WatchStatus.WATCHING.name }
            .mapNotNull { entity -> allMedia.find { it.id == entity.mediaId }?.to(entity) }
    }
    val topRatedHeroes = remember(allCharacters) {
        allCharacters.sortedByDescending { it.popularityScore }.take(12)
    }

    if (allMedia.isEmpty()) {
        EmptyState(
            icon = Icons.Rounded.Search,
            title = "Nothing to show yet",
            message = "The catalog could not be loaded. Pull the app open again once the server is running.",
            modifier = Modifier.fillMaxSize()
        )
        return
    }

    UniverseAccent(universe = activeUniverse) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundDark),
            // Bottom padding clears the floating nav pill.
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            item {
                TopBar(
                    displayName = session?.displayName,
                    onAccountClick = onRequestSignIn,
                    onSearchClick = onNavigateToDiscover
                )
            }

            item {
                FeaturedPager(
                    featured = featured,
                    pagerState = pagerState,
                    onOpen = onNavigateToMedia,
                    onPlayTrailer = { viewModel.showTrailer(it) },
                    isSaved = { id -> watchItems.any { it.mediaId == id } },
                    onToggleSave = { id ->
                        val current = watchItems.find { it.mediaId == id }
                        viewModel.setWatchStatus(
                            id,
                            if (current == null || current.watchStatus == WatchStatus.NONE.name) {
                                WatchStatus.WANT_TO_WATCH
                            } else {
                                WatchStatus.NONE
                            }
                        )
                    }
                )
            }

            if (continueWatching.isNotEmpty()) {
                item { Spacer(Modifier.height(34.dp)) }
                item { SectionHeader(title = "Continue watching", subtitle = "Pick up where you left off") }
                item { Spacer(Modifier.height(14.dp)) }
                items(continueWatching, key = { it.first.id }) { (media, entity) ->
                    Box(Modifier.padding(horizontal = 20.dp, vertical = 5.dp)) {
                        WideMediaCard(
                            media = media,
                            onClick = { onNavigateToMedia(media.id) },
                            progressPercent = entity.progressPercent.coerceAtLeast(12)
                        )
                    }
                }
            }

            if (trending.isNotEmpty()) {
                item { Spacer(Modifier.height(34.dp)) }
                item {
                    SectionHeader(
                        title = "Trending now",
                        subtitle = "What the multiverse is watching",
                        actionLabel = "All",
                        onActionClick = onNavigateToDiscover
                    )
                }
                item { Spacer(Modifier.height(14.dp)) }
                item {
                    MediaRail(
                        media = trending,
                        watchedIds = watchItems.filter {
                            it.watchStatus == WatchStatus.WATCHED.name
                        }.map { it.mediaId }.toSet(),
                        savedIds = watchItems.map { it.mediaId }.toSet(),
                        onOpen = onNavigateToMedia,
                        onToggleSave = { viewModel.toggleFavorite(it) }
                    )
                }
            }

            if (recommendations.isNotEmpty()) {
                item { Spacer(Modifier.height(34.dp)) }
                item {
                    SectionHeader(
                        title = "Made for you",
                        subtitle = if (watchItems.isEmpty()) {
                            "Highest rated across every universe"
                        } else {
                            "Based on what you have been watching"
                        }
                    )
                }
                item { Spacer(Modifier.height(14.dp)) }
                item {
                    MediaRail(
                        media = recommendations,
                        watchedIds = emptySet(),
                        savedIds = watchItems.map { it.mediaId }.toSet(),
                        onOpen = onNavigateToMedia,
                        onToggleSave = { viewModel.toggleFavorite(it) }
                    )
                }
            }

            item { Spacer(Modifier.height(34.dp)) }
            item {
                SectionHeader(
                    title = "Universes",
                    subtitle = "Explore each continuity end to end",
                    actionLabel = "Timeline",
                    onActionClick = onNavigateToTimeline
                )
            }
            item { Spacer(Modifier.height(14.dp)) }
            item { UniverseRail(universes = catalog.universes, onOpen = onNavigateToTimeline) }

            item { Spacer(Modifier.height(34.dp)) }
            item { SectionHeader(title = "Legends", subtitle = "The most iconic figures in comics") }
            item { Spacer(Modifier.height(14.dp)) }
            item { CharacterRail(characters = topRatedHeroes, onOpen = onNavigateToCharacter) }

            item { Spacer(Modifier.height(34.dp)) }
            item { SectionHeader(title = "Your record", subtitle = "Everything you have tracked") }
            item { Spacer(Modifier.height(14.dp)) }
            item {
                StatsStrip(
                    movies = stats.moviesWatched,
                    shows = stats.showsWatched,
                    hours = stats.totalHoursWatched,
                    tracked = stats.totalTrackedCount
                )
            }

            if (session == null) {
                item { Spacer(Modifier.height(24.dp)) }
                item { SyncPrompt(onSignIn = onRequestSignIn) }
            }
        }
    }
}

@Composable
private fun TopBar(
    displayName: String?,
    onAccountClick: () -> Unit,
    onSearchClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = if (displayName.isNullOrEmpty()) "Welcome to" else "Welcome back,",
                style = MaterialTheme.typography.labelMedium,
                color = TextTertiary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = displayName?.takeIf { it.isNotEmpty() } ?: "HEROVERSE",
                style = MaterialTheme.typography.displaySmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconPill(icon = Icons.Rounded.Search, description = "Search", onClick = onSearchClick)
        Spacer(Modifier.width(10.dp))
        IconPill(
            icon = Icons.Rounded.Person,
            description = if (displayName == null) "Sign in" else "Account",
            onClick = onAccountClick,
            highlighted = displayName != null
        )
    }
}

@Composable
private fun IconPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
    highlighted: Boolean = false
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(if (highlighted) AccentPrimary.copy(alpha = 0.16f) else GlassWhite5)
            .border(1.dp, CardStrokeSubtle, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (highlighted) AccentPrimary else TextSecondary,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun FeaturedPager(
    featured: List<MediaItem>,
    pagerState: androidx.compose.foundation.pager.PagerState,
    onOpen: (String) -> Unit,
    onPlayTrailer: (MediaItem) -> Unit,
    isSaved: (String) -> Boolean,
    onToggleSave: (String) -> Unit
) {
    Column {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 14.dp,
            contentPadding = PaddingValues(horizontal = 20.dp),
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val media = featured[page]
            // Slight parallax/settle on the neighbouring pages.
            val offset = (
                (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                ).absoluteValue
            val scale by animateFloatAsState(
                targetValue = if (offset < 0.5f) 1f else 0.95f,
                animationSpec = tween(220),
                label = "featured_scale"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.82f)
                    .scale(scale)
                    .clip(RoundedCornerShape(26.dp))
                    .clickable { onOpen(media.id) }
            ) {
                MediaHero(media = media, modifier = Modifier.fillMaxSize())

                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.42f to Color.Black.copy(alpha = 0.35f),
                                1f to Color.Black.copy(alpha = 0.92f)
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(22.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MetaChip(text = media.universe.shortName, color = accentFor(media.universe))
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = AccentGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${media.rating}",
                            style = MaterialTheme.typography.labelMedium,
                            color = AccentGold
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = media.title,
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (media.tagLine.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = media.tagLine,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.74f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryActionButton(
                            label = "Trailer",
                            icon = Icons.Rounded.PlayArrow,
                            onClick = { onPlayTrailer(media) },
                            accent = accentFor(media.universe)
                        )
                        SecondaryActionButton(
                            label = if (isSaved(media.id)) "Saved" else "Save",
                            icon = Icons.Rounded.Bookmark,
                            onClick = { onToggleSave(media.id) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(featured.size) { index ->
                val selected = pagerState.currentPage == index
                Box(
                    Modifier
                        .padding(horizontal = 3.dp)
                        .height(4.dp)
                        .width(if (selected) 22.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (selected) AccentPrimary else TextTertiary.copy(alpha = 0.45f))
                )
            }
        }
    }
}

@Composable
private fun MediaRail(
    media: List<MediaItem>,
    watchedIds: Set<String>,
    savedIds: Set<String>,
    onOpen: (String) -> Unit,
    onToggleSave: (String) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(media, key = { it.id }) { item ->
            MediaCard(
                media = item,
                onClick = { onOpen(item.id) },
                isInWatchlist = item.id in savedIds,
                isWatched = item.id in watchedIds,
                onWatchlistToggle = { onToggleSave(item.id) }
            )
        }
    }
}

@Composable
private fun UniverseRail(universes: List<SuperUniverse>, onOpen: () -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(universes, key = { it.id }) { universe ->
            val accent = accentFor(universe.code)
            Column(
                modifier = Modifier
                    .width(210.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(SurfaceVariantDark)
                    .border(1.dp, CardStrokeSubtle, RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpen)
                    .padding(16.dp)
            ) {
                Box(
                    Modifier
                        .width(32.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = universe.code.shortName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = universe.tagLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.height(32.dp)
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${universe.totalMoviesCount} films",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "${universe.totalShowsCount} shows",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary
                    )
                }
            }
        }
    }
}

@Composable
private fun CharacterRail(characters: List<HeroCharacter>, onOpen: (String) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(characters, key = { it.id }) { character ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(84.dp)
                    .clickable { onOpen(character.id) }
            ) {
                Box(
                    Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .border(2.dp, Color(character.accentColor).copy(alpha = 0.7f), CircleShape)
                ) {
                    CharacterPortrait(character = character, modifier = Modifier.fillMaxSize())
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = character.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                AccentMeter(
                    progress = character.powerLevel / 100f,
                    accent = Color(character.accentColor),
                    height = 3
                )
            }
        }
    }
}

@Composable
private fun StatsStrip(movies: Int, shows: Int, hours: Int, tracked: Int) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StatTile(
                value = "$movies",
                label = "Films watched",
                icon = Icons.Rounded.PlayArrow,
                modifier = Modifier.width(140.dp)
            )
        }
        item {
            StatTile(
                value = "$shows",
                label = "Series watched",
                icon = Icons.Rounded.LocalFireDepartment,
                modifier = Modifier.width(140.dp)
            )
        }
        item {
            StatTile(
                value = "${hours}h",
                label = "Hours logged",
                icon = Icons.Rounded.Schedule,
                modifier = Modifier.width(140.dp)
            )
        }
        item {
            StatTile(
                value = "$tracked",
                label = "In your vault",
                icon = Icons.Rounded.Bookmark,
                modifier = Modifier.width(140.dp)
            )
        }
    }
}

@Composable
private fun SyncPrompt(onSignIn: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(SurfaceVariantDark)
            .border(1.dp, CardStrokeSubtle, RoundedCornerShape(20.dp))
            .clickable(onClick = onSignIn)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = AccentPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = "Back up your vault",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Create a free account to sync ratings and progress across devices.",
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary
            )
        }
    }
}
