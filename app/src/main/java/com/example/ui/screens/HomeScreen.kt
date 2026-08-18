package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.HeroCharacter
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.UniverseType
import com.example.data.model.WatchStatus
import com.example.ui.components.HeroBanner
import com.example.ui.components.MediaCard
import com.example.ui.components.WideMediaCard
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.CardStrokeSubtle
import com.example.ui.theme.GlassWhite10
import com.example.ui.theme.GlassWhite5
import com.example.ui.theme.PrimaryCyan
import com.example.ui.theme.SecondaryPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.viewmodel.HeroVerseViewModel

@Composable
fun HomeScreen(
    viewModel: HeroVerseViewModel,
    onNavigateToMedia: (String) -> Unit,
    onNavigateToCharacter: (String) -> Unit,
    onNavigateToDiscover: () -> Unit,
    onNavigateToTimeline: () -> Unit
) {
    val allMedia = viewModel.allMedia
    val allCharacters = viewModel.allCharacters
    val watchItems by viewModel.watchItems.collectAsState()
    val recommendations by viewModel.recommendations.collectAsState()

    val featuredMedia = allMedia.find { it.id == "spider_across_verse" } ?: allMedia.first()
    val mcuMedia = allMedia.filter { it.universe == UniverseType.MCU }
    val dcuMedia = allMedia.filter { it.universe == UniverseType.DCU || it.universe == UniverseType.ANIMATED_DC }
    val animatedMedia = allMedia.filter { it.type == MediaType.ANIMATED_MOVIE || it.type == MediaType.ANIMATED_SERIES }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .testTag("home_screen"),
        contentPadding = PaddingValues(bottom = 90.dp)
    ) {
        // Bold Typography App Header
        item {
            HeaderSection(
                onSearchClick = onNavigateToDiscover
            )
        }

        // Hero Cinematic Banner
        item {
            val watchItem = watchItems.find { it.mediaId == featuredMedia.id }
            val isInWatchlist = watchItem?.watchStatus == WatchStatus.PLAN_TO_WATCH.name
            val isWatched = watchItem?.watchStatus == WatchStatus.WATCHED.name

            HeroBanner(
                media = featuredMedia,
                onViewDetails = { onNavigateToMedia(featuredMedia.id) },
                onPlayTrailer = { viewModel.showTrailer(featuredMedia) },
                onWatchlistToggle = {
                    val next = if (isInWatchlist || isWatched) WatchStatus.NONE else WatchStatus.PLAN_TO_WATCH
                    viewModel.setWatchStatus(featuredMedia.id, next)
                },
                isInWatchlist = isInWatchlist,
                isWatched = isWatched,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))
        }

        // Trending Heroes Carousel (Bold Typography Circular Avatar pattern)
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(
                    title = "TRENDING HEROES",
                    actionText = "SEE ALL",
                    onActionClick = onNavigateToDiscover
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(allCharacters.take(8)) { character ->
                        TrendingHeroAvatar(
                            character = character,
                            onClick = { onNavigateToCharacter(character.id) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(28.dp))
            }
        }

        // Recommended For You
        item {
            MediaSectionRow(
                title = "RECOMMENDED FOR YOU",
                tagline = "Curated based on your multiverse taste",
                items = recommendations,
                watchItems = watchItems,
                onMediaClick = onNavigateToMedia,
                onWatchlistToggle = { item, isInList ->
                    viewModel.setWatchStatus(item.id, if (isInList) WatchStatus.NONE else WatchStatus.PLAN_TO_WATCH)
                }
            )
            Spacer(modifier = Modifier.height(24.dp))
        }

        // Latest Trailers & Teasers Spotlight
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
            ) {
                SectionHeader(
                    title = "FEATURED TRAILERS & TEASERS",
                    actionText = "PLAY ALL",
                    onActionClick = { viewModel.showTrailer(featuredMedia) }
                )
                Spacer(modifier = Modifier.height(12.dp))
                allMedia.take(3).forEach { item ->
                    WideMediaCard(
                        media = item,
                        onClick = { viewModel.showTrailer(item) },
                        progressPercent = if (item.id == "spider_across_verse") 75 else 0,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Marvel Cinematic Universe Carousel
        item {
            MediaSectionRow(
                title = "MARVEL CINEMATIC UNIVERSE",
                tagline = "Sacred timeline & Multiverse saga",
                items = mcuMedia,
                watchItems = watchItems,
                onMediaClick = onNavigateToMedia,
                onWatchlistToggle = { item, isInList ->
                    viewModel.setWatchStatus(item.id, if (isInList) WatchStatus.NONE else WatchStatus.PLAN_TO_WATCH)
                }
            )
            Spacer(modifier = Modifier.height(24.dp))
        }

        // DC Universe & Elseworlds
        item {
            MediaSectionRow(
                title = "DC UNIVERSE & ELSEWORLDS",
                tagline = "Gods, monsters, and the Dark Knight",
                items = dcuMedia,
                watchItems = watchItems,
                onMediaClick = onNavigateToMedia,
                onWatchlistToggle = { item, isInList ->
                    viewModel.setWatchStatus(item.id, if (isInList) WatchStatus.NONE else WatchStatus.PLAN_TO_WATCH)
                }
            )
            Spacer(modifier = Modifier.height(24.dp))
        }

        // Animated Masterpieces
        item {
            MediaSectionRow(
                title = "ANIMATED MASTERPIECES",
                tagline = "Groundbreaking animation and comic adaptations",
                items = animatedMedia,
                watchItems = watchItems,
                onMediaClick = onNavigateToMedia,
                onWatchlistToggle = { item, isInList ->
                    viewModel.setWatchStatus(item.id, if (isInList) WatchStatus.NONE else WatchStatus.PLAN_TO_WATCH)
                }
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun HeaderSection(
    onSearchClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "THE MULTIVERSE",
                style = MaterialTheme.typography.labelMedium,
                color = PrimaryCyan,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.5.sp
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "HERO",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    color = TextPrimary
                )
                Text(
                    text = "VERSE",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    color = PrimaryCyan
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Search button
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(GlassWhite5)
                    .border(1.dp, GlassWhite10, CircleShape)
                    .clickable(onClick = onSearchClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            // User Avatar with gradient border
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(PrimaryCyan, SecondaryPurple)
                        )
                    )
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color(0xFF151820)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "HV",
                        style = MaterialTheme.typography.labelSmall,
                        color = PrimaryCyan,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.5.sp
        )
        if (actionText != null && onActionClick != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelSmall,
                color = PrimaryCyan,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp,
                modifier = Modifier.clickable(onClick = onActionClick)
            )
        }
    }
}

@Composable
private fun TrendingHeroAvatar(
    character: HeroCharacter,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clickable(onClick = onClick)
            .testTag("trending_hero_${character.id}")
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .border(2.dp, PrimaryCyan, CircleShape)
                .padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Color(character.accentColor).copy(alpha = 0.3f))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_avatar),
                    contentDescription = character.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = character.name,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun MediaSectionRow(
    title: String,
    tagline: String,
    items: List<MediaItem>,
    watchItems: List<com.example.data.local.WatchItemEntity>,
    onMediaClick: (String) -> Unit,
    onWatchlistToggle: (MediaItem, Boolean) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(items) { media ->
                val entity = watchItems.find { it.mediaId == media.id }
                val isInWatchlist = entity?.watchStatus == WatchStatus.PLAN_TO_WATCH.name
                val isWatched = entity?.watchStatus == WatchStatus.WATCHED.name

                MediaCard(
                    media = media,
                    onClick = { onMediaClick(media.id) },
                    isInWatchlist = isInWatchlist,
                    isWatched = isWatched,
                    onWatchlistToggle = { onWatchlistToggle(media, isInWatchlist || isWatched) }
                )
            }
        }
    }
}
