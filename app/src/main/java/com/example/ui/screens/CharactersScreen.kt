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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Alignment as HeroAlignment
import com.example.data.model.UniverseType
import com.example.ui.components.CharacterCard
import com.example.ui.components.LargeCharacterCard
import com.example.ui.components.TeamCard
import com.example.ui.components.UniverseCard
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.CardStrokeSubtle
import com.example.ui.theme.GlassWhite10
import com.example.ui.theme.GlassWhite5
import com.example.ui.theme.AccentPrimary
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.viewmodel.HeroVerseViewModel

@Composable
fun CharactersScreen(
    viewModel: HeroVerseViewModel,
    onNavigateToCharacter: (String) -> Unit,
    onNavigateToTeam: (String) -> Unit,
    onNavigateToUniverse: (String) -> Unit
) {
    val catalog by viewModel.catalog.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabTitles = listOf("CHARACTERS", "TEAMS", "UNIVERSES")

    val filteredCharacters by viewModel.filteredCharacters.collectAsState()
    val allTeams = catalog.teams
    val allUniverses = catalog.universes

    val selectedAlignment by viewModel.characterAlignmentFilter.collectAsState()
    val selectedUniverse by viewModel.selectedUniverseFilter.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .statusBarsPadding()
            .testTag("characters_screen")
    ) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = "ENCYCLOPEDIA",
                style = MaterialTheme.typography.labelSmall,
                color = AccentPrimary,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp
            )
            Text(
                text = "HEROES & FACTIONS",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Black
            )
        }

        // Main Category Tabs
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = BackgroundDark,
            contentColor = AccentPrimary,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = AccentPrimary,
                    height = 3.dp
                )
            },
            divider = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(GlassWhite10)
                )
            },
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            tabTitles.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selectedTab == index) FontWeight.Black else FontWeight.Bold,
                            color = if (selectedTab == index) AccentPrimary else TextSecondary,
                            letterSpacing = 1.sp
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (selectedTab) {
            0 -> {
                // Characters Tab
                Column(modifier = Modifier.fillMaxSize()) {
                    // Alignment Filter Row
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 10.dp)
                    ) {
                        item {
                            FilterPill(
                                title = "ALL ALIGNMENTS",
                                isSelected = selectedAlignment == null,
                                onClick = { viewModel.setCharacterAlignmentFilter(null) }
                            )
                        }
                        items(HeroAlignment.entries.toTypedArray()) { alignment ->
                            FilterPill(
                                title = alignment.displayName.uppercase(),
                                isSelected = selectedAlignment == alignment,
                                onClick = { viewModel.setCharacterAlignmentFilter(alignment) }
                            )
                        }
                    }

                    // Universe Filter Row
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 12.dp)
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

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp, top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredCharacters, key = { it.id }) { character ->
                            CharacterCard(
                                character = character,
                                onClick = {
                                    viewModel.markCharacterExplored()
                                    onNavigateToCharacter(character.id)
                                },
                                cardWidth = 170
                            )
                        }
                    }
                }
            }
            1 -> {
                // Teams Tab
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 90.dp, top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Text(
                            text = "LEGENDARY ALLIANCES & SQUADS",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    items(allTeams, key = { it.id }) { team ->
                        TeamCard(
                            team = team,
                            onClick = { onNavigateToTeam(team.id) }
                        )
                    }
                }
            }
            2 -> {
                // Universes Tab
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 90.dp, top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Text(
                            text = "THE MULTIVERSE CONTINUITY",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    items(allUniverses, key = { it.id }) { universe ->
                        UniverseCard(
                            universe = universe,
                            onClick = { onNavigateToUniverse(universe.id) }
                        )
                    }
                }
            }
        }
    }
}
