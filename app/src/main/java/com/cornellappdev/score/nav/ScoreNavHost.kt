package com.cornellappdev.score.nav

import GameScoreSummaryScreenDetail
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.toRoute
import com.cornellappdev.score.auth.AuthState
import com.cornellappdev.score.auth.AuthStatusOverlay
import com.cornellappdev.score.viewmodel.AccountViewModel
import com.cornellappdev.score.screen.BookmarksScreen
import com.cornellappdev.score.screen.ProfileScreen
import com.cornellappdev.score.model.ScoreEvent
import com.cornellappdev.score.nav.root.ScoreScreens
import com.cornellappdev.score.nav.root.ScoreScreens.Home
import com.cornellappdev.score.screen.GameDetailsScreen
import com.cornellappdev.score.screen.HomeScreen
import com.cornellappdev.score.screen.PastGamesScreen
import com.cornellappdev.score.screen.highlights.HighlightsScreen
import com.cornellappdev.score.screen.highlights.HighlightsSearchScreen
import com.cornellappdev.score.screen.highlights.HighlightsSubScreen
import com.cornellappdev.score.screen.highlights.HighlightsSubScreenType
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

@Composable
fun ScoreNavHost(
    navController: NavHostController,
    onSignIn: () -> Unit,
    welcomeName: String? = null,
    showWelcomeBanner: Boolean = false,
    accountViewModel: AccountViewModel = hiltViewModel(),
) {
    val currentWelcomeName by rememberUpdatedState(welcomeName)
    val shouldShowWelcomeBanner by rememberUpdatedState(showWelcomeBanner)

    // This ViewModelStoreOwner is used to scope the past and home screen view models to the root
    //  screen instead of their individual tabs. This way the view models are not reconstructed
    //  everytime you switch tabs.
    val mainScreenViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current)

    NavHost(
        navController = navController,
        startDestination = Home
    ) {
        composable<Home> {
            CompositionLocalProvider(LocalViewModelStoreOwner provides mainScreenViewModelStoreOwner) {
                HomeScreen(
                    welcomeName = currentWelcomeName,
                    showWelcomeBanner = shouldShowWelcomeBanner,
                    navigateToGameDetails = {
                        navController.navigate(ScoreScreens.GameDetailsPage(it))
                    },
                    navigateToProfile = {
                        navController.navigate(ScoreScreens.ProfileScreen) { launchSingleTop = true }
                    }
                )
            }
        }
        composable<ScoreScreens.ScoresScreen> {
            CompositionLocalProvider(LocalViewModelStoreOwner provides mainScreenViewModelStoreOwner) {
                PastGamesScreen(
                    navigateToGameDetails = {
                        navController.navigate(ScoreScreens.GameDetailsPage(it))
                    },
                    navigateToProfile = {
                        navController.navigate(ScoreScreens.ProfileScreen) { launchSingleTop = true }
                    }
                )
            }
        }
        composable<ScoreScreens.GameDetailsPage> {
            GameDetailsScreen(
                onBackArrow = {
                    navController.navigateUp()
                },
                navigateToGameScoreSummary = { scoreEvents: List<ScoreEvent> ->
                    val scoreEventsJson =
                        Json.encodeToString(ListSerializer(ScoreEvent.serializer()), scoreEvents)
                    navController.navigate(ScoreScreens.GameScoreSummaryPage(scoreEventsJson))
                }
            )
        }

        composable<ScoreScreens.GameScoreSummaryPage> { backStackEntry ->
            val route = backStackEntry.toRoute<ScoreScreens.GameScoreSummaryPage>()
            val scoreEvents: List<ScoreEvent> = Json.decodeFromString(route.scoreEvents)
            GameScoreSummaryScreenDetail(scoreEvents = scoreEvents, onBackArrow = {
                navController.navigateUp()
            })
        }

        composable<ScoreScreens.HighlightsScreen> {
            val profile by accountViewModel.profile.collectAsStateWithLifecycle()
            val auth by accountViewModel.authState.collectAsStateWithLifecycle()
            val accountStatus by accountViewModel.status.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalViewModelStoreOwner provides mainScreenViewModelStoreOwner) {
                HighlightsScreen(
                    toSearchScreen = {
                        navController.navigate(
                            ScoreScreens.HighlightsSearchScreen(
                                HighlightsSubScreenType.ALL
                            )
                        )
                    },
                    bookmarkedIds = profile.bookmarkedHighlightIds,
                    onToggleBookmark = {
                        if (auth is AuthState.SignedIn) accountViewModel.toggleBookmark(it)
                        else onSignIn()
                    },
                    toSubScreen = { subScreenType ->
                        navController.navigate(ScoreScreens.HighlightsSubScreen(subScreenType))
                    })
            }
            AuthStatusOverlay(accountStatus, accountViewModel::dismissError)
        }

        composable<ScoreScreens.HighlightsSubScreen> { backStackEntry ->
            CompositionLocalProvider(LocalViewModelStoreOwner provides mainScreenViewModelStoreOwner) {
                val route = backStackEntry.toRoute<ScoreScreens.HighlightsSubScreen>()
                val subScreenType = route.subScreenType

                HighlightsSubScreen(
                    toSearchScreen = {
                        navController.navigate(
                            ScoreScreens.HighlightsSearchScreen(subScreenType)
                        )
                    },
                    navigateBack = { navController.popBackStack() },
                    subScreenType = subScreenType
                )
            }
        }

        composable<ScoreScreens.HighlightsSearchScreen> { backStackEntry ->
            CompositionLocalProvider(LocalViewModelStoreOwner provides mainScreenViewModelStoreOwner) {

                val route =
                    backStackEntry.toRoute<ScoreScreens.HighlightsSearchScreen>()

                val searchScreenType = route.subScreenType

                HighlightsSearchScreen(
                    searchScreenType = searchScreenType,
                    navigateBack = { navController.popBackStack() }
                )
            }
        }

        // Scoped like the tabs, so these share the AccountViewModel used by the highlights tab.
        composable<ScoreScreens.BookmarksScreen> {
            CompositionLocalProvider(LocalViewModelStoreOwner provides mainScreenViewModelStoreOwner) {
                BookmarksScreen(
                    onSignIn = onSignIn,
                    onBack = { navController.navigateUp() },
                )
            }
        }
        composable<ScoreScreens.ProfileScreen> {
            CompositionLocalProvider(LocalViewModelStoreOwner provides mainScreenViewModelStoreOwner) {
                ProfileScreen(
                    onShowBookmarks = { navController.navigate(ScoreScreens.BookmarksScreen) },
                    onSignIn = onSignIn,
                )
            }
        }
    }
}
