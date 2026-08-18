package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MediaType
import com.example.data.model.UniverseType
import com.example.data.model.WatchStatus
import com.example.ui.components.EmptyState
import com.example.ui.components.MediaCard
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.CardStrokeSubtle
import com.example.ui.theme.GlassWhite10
import com.example.ui.theme.GlassWhite5
import com.example.ui.theme.PrimaryCyan
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceVariantDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.viewmodel.HeroVerseViewModel

@Composable
fun DiscoverScreen(
    viewModel: HeroVerseViewModel,
    onNavigateToMedia: (String) -> Unit
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val filteredMedia by viewModel.filteredMedia.collectAsState()
    val selectedUniverse by viewModel.selectedUniverseFilter.collectAsState()
    val selectedMediaType by viewModel.selectedMediaTypeFilter.collectAsState()
    val selectedGenre by viewModel.selectedGenreFilter.collectAsState()
    val watchItems by viewModel.watchItems.collectAsState()

    val popularGenres = listOf("Action", "Multiverse", "Cosmic", "Street Level", "Sci-Fi", "Dark / Crime")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .statusBarsPadding()
            .testTag("discover_screen")
    ) {
        // Title & Search Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = "SEARCH & DISCOVER",
                style = MaterialTheme.typography.labelSmall,
                color = PrimaryCyan,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp
            )
            Text(
                text = "EXPLORE THE MULTIVERSE",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Black
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.onSearchQueryChange(it) },
                placeholder = {
                    Text(
                        "Search superheroes, movies, sagas, cast...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextTertiary
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = PrimaryCyan,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            tint = TextSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { viewModel.onSearchQueryChange("") }
                        )
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryCyan,
                    unfocusedBorderColor = GlassWhite10,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = SurfaceDark,
                    unfocusedContainerColor = SurfaceDark
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input")
            )
        }

        // Universe Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            item {
                FilterPill(
                    title = "ALL UNIVERSES",
                    isSelected = selectedUniverse == null,
                    onClick = { viewModel.setUniverseFilter(null) }
                )
            }
            items(UniverseType.entries.toTypedArray()) { universe ->
                FilterPill(
                    title = universe.shortName,
                    isSelected = selectedUniverse == universe,
                    onClick = { viewModel.setUniverseFilter(universe) }
                )
            }
        }

        // Media Type & Genre Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            item {
                FilterPill(
                    title = "ALL TYPES",
                    isSelected = selectedMediaType == null,
                    onClick = { viewModel.setMediaTypeFilter(null) }
                )
            }
            items(MediaType.entries.toTypedArray()) { type ->
                FilterPill(
                    title = type.displayName.uppercase(),
                    isSelected = selectedMediaType == type,
                    onClick = { viewModel.setMediaTypeFilter(type) }
                )
            }
            items(popularGenres) { genre ->
                FilterPill(
                    title = genre.uppercase(),
                    isSelected = selectedGenre == genre,
                    onClick = { viewModel.setGenreFilter(genre) }
                )
            }
        }

        // Results Status Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${filteredMedia.size} TITLES FOUND",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            if (selectedUniverse != null || selectedMediaType != null || selectedGenre != null || searchQuery.isNotEmpty()) {
                Text(
                    text = "RESET FILTERS",
                    style = MaterialTheme.typography.labelSmall,
                    color = PrimaryCyan,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.clickable {
                        viewModel.onSearchQueryChange("")
                        viewModel.setUniverseFilter(null)
                        viewModel.setMediaTypeFilter(null)
                        viewModel.setGenreFilter(null)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Grid Content
        if (filteredMedia.isEmpty()) {
            EmptyState(
                title = "No Superhero Titles Found",
                subtitle = "Try adjusting your search query, universe selection, or media type filters.",
                actionButtonText = "Reset All Filters",
                onActionClick = {
                    viewModel.onSearchQueryChange("")
                    viewModel.setUniverseFilter(null)
                    viewModel.setMediaTypeFilter(null)
                    viewModel.setGenreFilter(null)
                }
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp, top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredMedia, key = { it.id }) { media ->
                    val entity = watchItems.find { it.mediaId == media.id }
                    val isInWatchlist = entity?.watchStatus == WatchStatus.PLAN_TO_WATCH.name
                    val isWatched = entity?.watchStatus == WatchStatus.WATCHED.name

                    MediaCard(
                        media = media,
                        onClick = { onNavigateToMedia(media.id) },
                        isInWatchlist = isInWatchlist,
                        isWatched = isWatched,
                        onWatchlistToggle = {
                            val next = if (isInWatchlist || isWatched) WatchStatus.NONE else WatchStatus.PLAN_TO_WATCH
                            viewModel.setWatchStatus(media.id, next)
                        },
                        cardWidth = 170,
                        cardHeight = 220
                    )
                }
            }
        }
    }
}

@Composable
fun FilterPill(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) PrimaryCyan else GlassWhite5)
            .border(
                1.dp,
                if (isSelected) PrimaryCyan else GlassWhite10,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) BackgroundDark else TextPrimary,
            fontWeight = FontWeight.Black,
            fontSize = 10.sp,
            letterSpacing = 0.5.sp
        )
    }
}
