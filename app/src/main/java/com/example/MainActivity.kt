package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.AuthSheet
import com.example.ui.components.BottomNavBar
import com.example.ui.components.NavTab
import com.example.ui.components.RatingModal
import com.example.ui.components.SyncBanner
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
        // The app is dark-only, so pin light system-bar icons. The default picks
        // them from the system theme, which left dark-on-dark status text on a
        // device in light mode.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val repository = (application as HeroVerseApplication).repository

        setContent {
            HeroVerseTheme {
                val viewModel: HeroVerseViewModel = viewModel(
                    factory = object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T =
                            HeroVerseViewModel(repository) as T
                    }
                )
                HeroVerseApp(viewModel = viewModel)
            }
        }
    }
}

private const val NAV_ANIM_MS = 280

@Composable
fun HeroVerseApp(viewModel: HeroVerseViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: NavTab.HOME.route

    val rootTabs = remember { NavTab.entries.map { it.route }.toSet() }
    val showBottomNav = currentRoute in rootTabs

    val activeTrailerMedia by viewModel.activeTrailerMedia.collectAsState()
    val activeRatingMedia by viewModel.activeRatingMedia.collectAsState()
    val watchItems by viewModel.watchItems.collectAsState()
    val syncState by viewModel.syncState.collectAsState()
    val session by viewModel.session.collectAsState()
    val authUiState by viewModel.authUiState.collectAsState()

    var showAuthSheet by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        Scaffold(
            containerColor = BackgroundDark,
            // The nav pill floats over content, so the Scaffold must not reserve
            // space for it; screens add their own bottom padding instead.
            bottomBar = {
                AnimatedVisibility(
                    visible = showBottomNav,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    BottomNavBar(
                        currentRoute = currentRoute,
                        onTabSelected = { tab ->
                            if (currentRoute != tab.route) {
                                navController.navigate(tab.route) {
                                    popUpTo(NavTab.HOME.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            }
        ) { _ ->
            NavHost(
                navController = navController,
                startDestination = NavTab.HOME.route,
                modifier = Modifier.fillMaxSize(),
                // Detail screens slide in from the right; tabs cross-fade.
                enterTransition = {
                    slideInHorizontally(tween(NAV_ANIM_MS)) { it / 6 } + fadeIn(tween(NAV_ANIM_MS))
                },
                exitTransition = { fadeOut(tween(NAV_ANIM_MS / 2)) },
                popEnterTransition = { fadeIn(tween(NAV_ANIM_MS)) },
                popExitTransition = {
                    slideOutHorizontally(tween(NAV_ANIM_MS)) { it / 6 } + fadeOut(tween(NAV_ANIM_MS))
                }
            ) {
                composable(NavTab.HOME.route) {
                    HomeScreen(
                        viewModel = viewModel,
                        onNavigateToMedia = { navController.navigate("media/$it") },
                        onNavigateToCharacter = { navController.navigate("character/$it") },
                        onNavigateToDiscover = { navController.navigate(NavTab.DISCOVER.route) },
                        onNavigateToTimeline = { navController.navigate(NavTab.TIMELINE.route) },
                        onRequestSignIn = { showAuthSheet = true }
                    )
                }

                composable(NavTab.DISCOVER.route) {
                    DiscoverScreen(
                        viewModel = viewModel,
                        onNavigateToMedia = { navController.navigate("media/$it") }
                    )
                }

                composable(NavTab.CHARACTERS.route) {
                    CharactersScreen(
                        viewModel = viewModel,
                        onNavigateToCharacter = { navController.navigate("character/$it") },
                        onNavigateToTeam = { navController.navigate("team/$it") },
                        onNavigateToUniverse = { navController.navigate("universe/$it") }
                    )
                }

                composable(NavTab.TIMELINE.route) {
                    TimelineScreen(
                        viewModel = viewModel,
                        onNavigateToMedia = { navController.navigate("media/$it") }
                    )
                }

                composable(NavTab.WATCHLIST.route) {
                    WatchlistScreen(
                        viewModel = viewModel,
                        onNavigateToMedia = { navController.navigate("media/$it") },
                        onNavigateToDiscover = { navController.navigate(NavTab.DISCOVER.route) },
                        onRequestSignIn = { showAuthSheet = true }
                    )
                }

                composable(
                    route = "media/{mediaId}",
                    arguments = listOf(navArgument("mediaId") { type = NavType.StringType })
                ) { entry ->
                    MediaDetailScreen(
                        mediaId = entry.arguments?.getString("mediaId").orEmpty(),
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToCharacter = { navController.navigate("character/$it") },
                        onNavigateToMedia = { navController.navigate("media/$it") }
                    )
                }

                composable(
                    route = "character/{characterId}",
                    arguments = listOf(navArgument("characterId") { type = NavType.StringType })
                ) { entry ->
                    CharacterDetailScreen(
                        characterId = entry.arguments?.getString("characterId").orEmpty(),
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToMedia = { navController.navigate("media/$it") }
                    )
                }

                composable(
                    route = "team/{teamId}",
                    arguments = listOf(navArgument("teamId") { type = NavType.StringType })
                ) { entry ->
                    TeamDetailScreen(
                        teamId = entry.arguments?.getString("teamId").orEmpty(),
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToCharacter = { navController.navigate("character/$it") },
                        onNavigateToMedia = { navController.navigate("media/$it") }
                    )
                }

                composable(
                    route = "universe/{universeId}",
                    arguments = listOf(navArgument("universeId") { type = NavType.StringType })
                ) { entry ->
                    UniverseDetailScreen(
                        universeId = entry.arguments?.getString("universeId").orEmpty(),
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToMedia = { navController.navigate("media/$it") },
                        onNavigateToCharacter = { navController.navigate("character/$it") }
                    )
                }
            }
        }

        // Connection state, pinned under the status bar so it never hides content.
        SyncBanner(
            syncState = syncState,
            onRetry = viewModel::refresh,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        activeTrailerMedia?.let { media ->
            TrailerModal(media = media, onDismiss = viewModel::hideTrailer)
        }

        activeRatingMedia?.let { media ->
            val entity = watchItems.find { it.mediaId == media.id }
            RatingModal(
                media = media,
                initialRating = entity?.userRating ?: 0f,
                initialNotes = entity?.userNotes.orEmpty(),
                onSaveRating = { rating, notes -> viewModel.saveRating(media.id, rating, notes) },
                onDismiss = viewModel::hideRating
            )
        }

        if (showAuthSheet) {
            AuthSheet(
                state = authUiState,
                session = session,
                onSignIn = viewModel::login,
                onSignUp = viewModel::register,
                onSignOut = viewModel::logout,
                onDismiss = {
                    showAuthSheet = false
                    viewModel.dismissAuthState()
                }
            )
        }
    }
}
