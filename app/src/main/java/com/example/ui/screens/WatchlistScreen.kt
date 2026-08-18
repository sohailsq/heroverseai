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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WatchItemEntity
import com.example.data.model.AchievementBadge
import com.example.data.model.MediaItem
import com.example.data.model.WatchStatus
import com.example.ui.components.EmptyState
import com.example.ui.theme.AccentGold
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.CardStrokeSubtle
import com.example.ui.theme.GlassWhite10
import com.example.ui.theme.GlassWhite5
import com.example.ui.theme.AccentPrimary
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceVariantDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.viewmodel.HeroVerseViewModel
import com.example.ui.viewmodel.UserStats

@Composable
fun WatchlistScreen(
    viewModel: HeroVerseViewModel,
    onNavigateToMedia: (String) -> Unit,
    onNavigateToDiscover: () -> Unit,
    onRequestSignIn: () -> Unit
) {
    val catalog by viewModel.catalog.collectAsState()
    val watchItems by viewModel.watchItems.collectAsState()
    val allMedia = catalog.media
    val stats by viewModel.userStats.collectAsState()
    val achievements by viewModel.achievements.collectAsState()
    val filterStatus by viewModel.watchlistFilter.collectAsState()
    val onlyFavorites by viewModel.onlyFavorites.collectAsState()

    val filteredList = watchItems.filter { item ->
        val matchesStatus = filterStatus == null || item.watchStatus == filterStatus?.name
        val matchesFav = !onlyFavorites || item.isFavorite
        matchesStatus && matchesFav
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .statusBarsPadding()
            .testTag("watchlist_screen"),
        contentPadding = PaddingValues(bottom = 90.dp)
    ) {
        // Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "PERSONAL VAULT",
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentPrimary,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "TRACKED & RATINGS",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Black
                )
            }
        }

        // Stats Dashboard Card
        item {
            StatsDashboard(stats = stats)
            Spacer(modifier = Modifier.height(18.dp))
        }

        // Achievements Showcase
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MULTIVERSE BADGES",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Black
                    )
                    val unlockedCount = achievements.count { it.isUnlocked }
                    Text(
                        text = "$unlockedCount / ${achievements.size} UNLOCKED",
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentPrimary,
                        fontWeight = FontWeight.Black
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(achievements, key = { it.id }) { badge ->
                        AchievementCard(badge = badge)
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }
        }

        // Status Filter Chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 14.dp)
            ) {
                item {
                    FilterPill(
                        title = "ALL SAVED (${watchItems.size})",
                        isSelected = filterStatus == null && !onlyFavorites,
                        onClick = {
                            viewModel.setWatchlistFilter(null)
                            if (onlyFavorites) viewModel.toggleOnlyFavorites()
                        }
                    )
                }
                item {
                    FilterPill(
                        title = "PLAN TO WATCH",
                        isSelected = filterStatus == WatchStatus.PLAN_TO_WATCH,
                        onClick = { viewModel.setWatchlistFilter(WatchStatus.PLAN_TO_WATCH) }
                    )
                }
                item {
                    FilterPill(
                        title = "WATCHING",
                        isSelected = filterStatus == WatchStatus.WATCHING,
                        onClick = { viewModel.setWatchlistFilter(WatchStatus.WATCHING) }
                    )
                }
                item {
                    FilterPill(
                        title = "WATCHED",
                        isSelected = filterStatus == WatchStatus.WATCHED,
                        onClick = { viewModel.setWatchlistFilter(WatchStatus.WATCHED) }
                    )
                }
                item {
                    FilterPill(
                        title = "FAVORITES ❤️",
                        isSelected = onlyFavorites,
                        onClick = { viewModel.toggleOnlyFavorites() }
                    )
                }
            }
        }

        // List of tracked items
        if (filteredList.isEmpty()) {
            item {
                EmptyState(
                    title = "Your Superhero Vault is Empty",
                    subtitle = "Discover iconic movies, TV shows, and animated sagas and add them to your watch tracker.",
                    actionButtonText = "Discover Superheroes",
                    onActionClick = onNavigateToDiscover
                )
            }
        } else {
            items(filteredList, key = { it.mediaId }) { entity ->
                val media = allMedia.find { it.id == entity.mediaId }
                if (media != null) {
                    WatchlistRowCard(
                        media = media,
                        entity = entity,
                        onClick = { onNavigateToMedia(media.id) },
                        onRateClick = { viewModel.showRating(media) },
                        onDeleteClick = { viewModel.removeWatchItem(media.id) },
                        onToggleStatus = { nextStatus ->
                            viewModel.setWatchStatus(media.id, nextStatus)
                        },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsDashboard(stats: UserStats) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariantDark),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .border(1.dp, CardStrokeSubtle, RoundedCornerShape(24.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(AccentPrimary.copy(alpha = 0.12f), Color.Transparent),
                        radius = 400f
                    )
                )
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "WATCH TRACKER SUMMARY",
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentPrimary,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "LEVEL: MULTIVERSE FAN",
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentGold,
                    fontWeight = FontWeight.Black
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatItem(title = "MOVIES", value = "${stats.moviesWatched}", icon = Icons.Rounded.Movie)
                StatItem(title = "SERIES", value = "${stats.showsWatched}", icon = Icons.Rounded.Tv)
                StatItem(title = "HOURS LOGGED", value = "${stats.totalHoursWatched}h", icon = Icons.Rounded.HourglassEmpty)
                StatItem(title = "TOTAL SAVED", value = "${stats.totalTrackedCount}", icon = Icons.Rounded.Bookmark)
            }
        }
    }
}

@Composable
private fun StatItem(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AccentPrimary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            fontWeight = FontWeight.Black
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun AchievementCard(badge: AchievementBadge) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (badge.isUnlocked) SurfaceElevated else SurfaceDark
        ),
        modifier = Modifier
            .width(170.dp)
            .border(
                1.dp,
                if (badge.isUnlocked) AccentPrimary.copy(alpha = 0.5f) else CardStrokeSubtle,
                RoundedCornerShape(18.dp)
            )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (badge.isUnlocked) AccentPrimary.copy(alpha = 0.2f) else GlassWhite5),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (badge.isUnlocked) Icons.Rounded.WorkspacePremium else Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (badge.isUnlocked) AccentPrimary else TextTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (badge.isUnlocked) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(AccentPrimary)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "UNLOCKED",
                            style = MaterialTheme.typography.labelSmall,
                            color = BackgroundDark,
                            fontWeight = FontWeight.Black,
                            fontSize = 8.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = badge.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (badge.isUnlocked) TextPrimary else TextSecondary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = badge.description,
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary,
                maxLines = 2,
                fontSize = 11.sp,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { badge.currentCount.toFloat() / badge.requiredCount },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = AccentPrimary,
                trackColor = SurfaceDark
            )
        }
    }
}

@Composable
private fun WatchlistRowCard(
    media: MediaItem,
    entity: WatchItemEntity,
    onClick: () -> Unit,
    onRateClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onToggleStatus: (WatchStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariantDark),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .border(1.dp, CardStrokeSubtle, RoundedCornerShape(18.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Poster thumbnail
            Box(
                modifier = Modifier
                    .size(width = 75.dp, height = 100.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                if (media.backdropResId != null) {
                    Image(
                        painter = painterResource(id = media.backdropResId),
                        contentDescription = media.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(media.posterColorSeed))
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = media.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${media.releaseYear} • ${media.type.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Rating & Status row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(AccentPrimary.copy(alpha = 0.2f))
                            .clickable {
                                val next = when (entity.watchStatus) {
                                    WatchStatus.PLAN_TO_WATCH.name -> WatchStatus.WATCHING
                                    WatchStatus.WATCHING.name -> WatchStatus.WATCHED
                                    else -> WatchStatus.PLAN_TO_WATCH
                                }
                                onToggleStatus(next)
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = entity.watchStatus.replace("_", " "),
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentPrimary,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.sp
                        )
                    }

                    if (entity.userRating > 0f) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = AccentGold,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "${entity.userRating}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (entity.userNotes.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "\"${entity.userNotes}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary,
                        maxLines = 1,
                        fontSize = 11.sp,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Quick Actions
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                IconButton(
                    onClick = onRateClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Rate",
                        tint = AccentPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove",
                        tint = TextTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
