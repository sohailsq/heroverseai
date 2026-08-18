package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TimelineNode
import com.example.data.model.UniverseType
import com.example.data.model.WatchStatus
import com.example.ui.components.getUniverseColor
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

@Composable
fun TimelineScreen(
    viewModel: HeroVerseViewModel,
    onNavigateToMedia: (String) -> Unit
) {
    val isChronological by viewModel.timelineChronological.collectAsState()
    val selectedUniverse by viewModel.timelineUniverseFilter.collectAsState()
    val watchItems by viewModel.watchItems.collectAsState()
    val nodes = viewModel.getTimelineNodes()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .statusBarsPadding()
            .testTag("timeline_screen")
    ) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = "CONTINUITY & SAGAS",
                style = MaterialTheme.typography.labelSmall,
                color = AccentPrimary,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp
            )
            Text(
                text = "MULTIVERSE TIMELINE",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Black
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Order Toggle Button Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceDark)
                    .border(1.dp, CardStrokeSubtle, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isChronological) AccentPrimary else Color.Transparent)
                        .clickable { if (!isChronological) viewModel.toggleTimelineOrder() }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "CHRONOLOGICAL STORY",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isChronological) BackgroundDark else TextSecondary,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (!isChronological) AccentPrimary else Color.Transparent)
                        .clickable { if (isChronological) viewModel.toggleTimelineOrder() }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "RELEASE ORDER",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (!isChronological) BackgroundDark else TextSecondary,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // Universe Filter
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            item {
                FilterPill(
                    title = "ALL SAGES",
                    isSelected = selectedUniverse == null,
                    onClick = { viewModel.setTimelineUniverseFilter(null) }
                )
            }
            items(UniverseType.entries.toTypedArray()) { universe ->
                FilterPill(
                    title = universe.shortName,
                    isSelected = selectedUniverse == universe,
                    onClick = { viewModel.setTimelineUniverseFilter(universe) }
                )
            }
        }

        // Vertical Animated Timeline List
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 90.dp, top = 8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(nodes, key = { it.mediaId }) { node ->
                val entity = watchItems.find { it.mediaId == node.mediaId }
                val isWatched = entity?.watchStatus == WatchStatus.WATCHED.name

                TimelineNodeRow(
                    node = node,
                    isWatched = isWatched,
                    onNodeClick = { onNavigateToMedia(node.mediaId) },
                    onToggleWatched = {
                        viewModel.setWatchStatus(
                            node.mediaId,
                            if (isWatched) WatchStatus.NONE else WatchStatus.WATCHED
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun TimelineNodeRow(
    node: TimelineNode,
    isWatched: Boolean,
    onNodeClick: () -> Unit,
    onToggleWatched: () -> Unit
) {
    val universeColor = getUniverseColor(node.universe)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("timeline_node_${node.mediaId}")
    ) {
        // Vertical line + connector dot column
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(36.dp)
        ) {
            // Circle Node
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (isWatched) AccentPrimary else SurfaceElevated)
                    .border(
                        2.dp,
                        if (isWatched) AccentPrimary else universeColor,
                        CircleShape
                    )
                    .clickable(onClick = onToggleWatched),
                contentAlignment = Alignment.Center
            ) {
                if (isWatched) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Watched",
                        tint = BackgroundDark,
                        modifier = Modifier.size(14.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(universeColor)
                    )
                }
            }

            // Connecting vertical line
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(115.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                if (isWatched) AccentPrimary.copy(alpha = 0.8f) else GlassWhite10,
                                GlassWhite5
                            )
                        )
                    )
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Node Content Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceVariantDark),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .clickable(onClick = onNodeClick)
                .border(
                    1.dp,
                    if (isWatched) AccentPrimary.copy(alpha = 0.4f) else CardStrokeSubtle,
                    RoundedCornerShape(18.dp)
                )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                // Top Tag row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(universeColor.copy(alpha = 0.25f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = node.universe.shortName,
                                style = MaterialTheme.typography.labelSmall,
                                color = universeColor,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.sp
                            )
                        }

                        Text(
                            text = node.phase,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary,
                            fontSize = 10.sp
                        )
                    }

                    // Story Year or Release Year
                    Text(
                        text = node.storyYearText,
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentPrimary,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = node.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Black
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = node.keyEventDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Released: ${node.releaseYear} • ${node.durationOrSeasons}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextTertiary,
                            fontSize = 11.sp
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = AccentGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${node.rating}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
