package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.HeroVerseDatabase
import com.example.data.repository.HeroVerseRepository
import com.example.ui.components.BottomNavBar
import com.example.ui.components.NavTab
import com.example.ui.components.RatingModal
import com.example.ui.components.TrailerModal
import com.example.ui.screens.CharacterDetailScreen
import com.example.ui.screens.CharactersScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MediaDetailScreen
import com.example.ui.screens.TeamDetailScreen
import com.example.ui.screens.TimelineScreen
import com.example.ui.screens.UniverseDetailScreen
import com.example.ui.screens.WatchlistScreen
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.HeroVerseTheme
import com.example.ui.viewmodel.HeroVerseViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = HeroVerseDatabase.getDatabase(applicationContext)
        val repository = HeroVerseRepository(database.watchItemDao())

        setContent {
            HeroVerseTheme {
                val viewModel: HeroVerseViewModel = viewModel(
                    factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                            return HeroVerseViewModel(repository) as T
                        }
                    }
                )

                HeroVerseApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun HeroVerseApp(viewModel: HeroVerseViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: NavTab.HOME.route

    val rootTabs = listOf(
        NavTab.HOME.route,
        NavTab.DISCOVER.route,
        NavTab.CHARACTERS.route,
        NavTab.TIMELINE.route,
        NavTab.WATCHLIST.route
    )
    val shouldShowBottomNav = currentRoute in rootTabs

    val activeTrailerMedia by viewModel.activeTrailerMedia.collectAsState()
    val activeRatingMedia by viewModel.activeRatingMedia.collectAsState()
    val watchItems by viewModel.watchItems.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        Scaffold(
            containerColor = BackgroundDark,
            bottomBar = {
                AnimatedVisibility(
                    visible = shouldShowBottomNav,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    BottomNavBar(
                        currentRoute = currentRoute,
                        onTabSelected = { tab ->
                            if (currentRoute != tab.route) {
                                navController.navigate(tab.route) {
                                    popUpTo(NavTab.HOME.route) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = NavTab.HOME.route,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                composable(NavTab.HOME.route) {
                    HomeScreen(
                        viewModel = viewModel,
                        onNavigateToMedia = { mediaId ->
                            navController.navigate("media/$mediaId")
                        },
                        onNavigateToCharacter = { charId ->
                            navController.navigate("character/$charId")
                        },
                        onNavigateToDiscover = {
                            navController.navigate(NavTab.DISCOVER.route)
                        },
                        onNavigateToTimeline = {
                            navController.navigate(NavTab.TIMELINE.route)
                        }
                    )
                }

                composable(NavTab.DISCOVER.route) {
                    DiscoverScreen(
                        viewModel = viewModel,
                        onNavigateToMedia = { mediaId ->
                            navController.navigate("media/$mediaId")
                        }
                    )
                }

                composable(NavTab.CHARACTERS.route) {
                    CharactersScreen(
                        viewModel = viewModel,
                        onNavigateToCharacter = { charId ->
                            navController.navigate("character/$charId")
                        },
                        onNavigateToTeam = { teamId ->
                            navController.navigate("team/$teamId")
                        },
                        onNavigateToUniverse = { universeId ->
                            navController.navigate("universe/$universeId")
                        }
                    )
                }

                composable(NavTab.TIMELINE.route) {
                    TimelineScreen(
                        viewModel = viewModel,
                        onNavigateToMedia = { mediaId ->
                            navController.navigate("media/$mediaId")
                        }
                    )
                }

                composable(NavTab.WATCHLIST.route) {
                    WatchlistScreen(
                        viewModel = viewModel,
                        onNavigateToMedia = { mediaId ->
                            navController.navigate("media/$mediaId")
                        },
                        onNavigateToDiscover = {
                            navController.navigate(NavTab.DISCOVER.route)
                        }
                    )
                }

                composable(
                    route = "media/{mediaId}",
                    arguments = listOf(navArgument("mediaId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val mediaId = backStackEntry.arguments?.getString("mediaId") ?: ""
                    MediaDetailScreen(
                        mediaId = mediaId,
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToCharacter = { charId ->
                            navController.navigate("character/$charId")
                        },
                        onNavigateToMedia = { newMediaId ->
                            navController.navigate("media/$newMediaId")
                        }
                    )
                }

                composable(
                    route = "character/{characterId}",
                    arguments = listOf(navArgument("characterId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val characterId = backStackEntry.arguments?.getString("characterId") ?: ""
                    CharacterDetailScreen(
                        characterId = characterId,
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToMedia = { mediaId ->
                            navController.navigate("media/$mediaId")
                        }
                    )
                }

                composable(
                    route = "team/{teamId}",
                    arguments = listOf(navArgument("teamId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val teamId = backStackEntry.arguments?.getString("teamId") ?: ""
                    TeamDetailScreen(
                        teamId = teamId,
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToCharacter = { charId ->
                            navController.navigate("character/$charId")
                        },
                        onNavigateToMedia = { mediaId ->
                            navController.navigate("media/$mediaId")
                        }
                    )
                }

                composable(
                    route = "universe/{universeId}",
                    arguments = listOf(navArgument("universeId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val universeId = backStackEntry.arguments?.getString("universeId") ?: ""
                    UniverseDetailScreen(
                        universeId = universeId,
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToMedia = { mediaId ->
                            navController.navigate("media/$mediaId")
                        },
                        onNavigateToCharacter = { charId ->
                            navController.navigate("character/$charId")
                        }
                    )
                }
            }
        }

        // Global Modals
        activeTrailerMedia?.let { media ->
            TrailerModal(
                media = media,
                onDismiss = { viewModel.hideTrailer() }
            )
        }

        activeRatingMedia?.let { media ->
            val entity = watchItems.find { it.mediaId == media.id }
            RatingModal(
                media = media,
                initialRating = entity?.userRating ?: 0f,
                initialNotes = entity?.userNotes ?: "",
                onSaveRating = { rating, notes ->
                    viewModel.saveRating(media.id, rating, notes)
                },
                onDismiss = { viewModel.hideRating() }
            )
        }
    }
}
