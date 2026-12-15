package com.cornellappdev.score.nav.root

import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cornellappdev.score.viewmodel.AccountViewModel
import com.cornellappdev.score.auth.AuthStatusOverlay
import com.cornellappdev.score.model.HighlightData
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cornellappdev.score.R
import com.cornellappdev.score.components.highlights.HighlightAccountActions
import com.cornellappdev.score.components.highlights.LocalHighlightAccountActions
import com.cornellappdev.score.nav.ScoreNavHost
import com.cornellappdev.score.nav.ScoreNavigationBar
import com.cornellappdev.score.screen.highlights.HighlightsSubScreenType
import com.cornellappdev.score.theme.LocalInfiniteLoading
import com.cornellappdev.score.theme.White
import kotlinx.serialization.Serializable

@Composable
fun RootNavigation(
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    welcomeName: String? = null,
    isLoggedIn: Boolean = false,
    navController: NavHostController = rememberNavController(),
    accountViewModel: AccountViewModel = hiltViewModel(),
    rootNavigationViewModel: RootNavigationViewModel = hiltViewModel(),
) {
    val profile by accountViewModel.profile.collectAsStateWithLifecycle()
    val accountStatus by accountViewModel.status.collectAsStateWithLifecycle()
    val uiState = rootNavigationViewModel.collectUiStateValue()
    val navBackStackEntry = navController.currentBackStackEntryAsState().value
    var welcomeBannerDismissed by rememberSaveable(isLoggedIn) { mutableStateOf(false) }

    LaunchedEffect(navBackStackEntry?.destination, isLoggedIn) {
        if (isLoggedIn && navBackStackEntry?.destination?.hasRoute<ScoreScreens.Home>() == false) {
            welcomeBannerDismissed = true
        }
    }

    val transition = rememberInfiniteTransition()
    // Animate a value from 0 to 1 infinitely
    val animatedValue = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = InfiniteRepeatableSpec(
            animation = keyframes {
                durationMillis = 2000
                0f at 0
                1f at 1000
                0f at 2000
            }
        ),
        label = "infinite loading"
    ).value

    LaunchedEffect(uiState.navigationEvent) {
        uiState.navigationEvent?.consumeSuspend { screen ->
            navController.navigate(screen)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(), bottomBar = {
            if (navBackStackEntry?.destination?.hasRoute<ScoreScreens.GameDetailsPage>() == true) {
                return@Scaffold
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .dropShadow(
                        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                        shadow = Shadow(
                            radius = 6.dp,
                            color = Color.Black.copy(alpha = 0.07f),
                            offset = DpOffset(0.dp, (-5).dp)
                        )
                    ),
                color = Color.White,
                shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
            ) {
                ScoreNavigationBar({ screen ->
                    navController.navigate(screen) {
                        popUpTo(ScoreScreens.Home) { saveState = true }
                        launchSingleTop = true
                        // Home remains on the stack. Restoring its saved stack can reopen
                        // Profile after arriving there from the favorites banner.
                        restoreState = screen != ScoreScreens.Home
                    }
                }, navBackStackEntry)
            }
        },
        containerColor = White
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            CompositionLocalProvider(
                LocalInfiniteLoading provides animatedValue,
                LocalHighlightAccountActions provides HighlightAccountActions(
                    signedIn = isLoggedIn,
                    onSignIn = onSignIn,
                    bookmarkedIds = profile.bookmarkedHighlightIds,
                    onToggleBookmark = { accountViewModel.toggleBookmark(HighlightData.Video(it)) },
                    busy = accountStatus.busy
                )
            ) {
                ScoreNavHost(
                    navController = navController,
                    onSignIn = onSignIn,
                    welcomeName = welcomeName,
                    showWelcomeBanner = isLoggedIn && !welcomeBannerDismissed,
                )
            }
        }
    }
    AuthStatusOverlay(accountStatus, accountViewModel::dismissError)
}


@Serializable
sealed class ScoreScreens {
    @Serializable
    data object Home : ScoreScreens()

    @Serializable
    data class GameDetailsPage(val gameId: String) : ScoreScreens()

    @Serializable
    data object ScoresScreen : ScoreScreens()

    @Serializable
    data class GameScoreSummaryPage(val gameId: String) : ScoreScreens()

    @Serializable
    data object HighlightsScreen : ScoreScreens()

    @Serializable
    data class HighlightsSubScreen(
        val subScreenType: HighlightsSubScreenType
    ) : ScoreScreens()

    @Serializable
    data class HighlightsSearchScreen(
        val subScreenType: HighlightsSubScreenType
    ) : ScoreScreens()

    @Serializable
    data object ProfileScreen : ScoreScreens()

    @Serializable
    data object BookmarksScreen : ScoreScreens()
}

data class NavItem(
    val screen: ScoreScreens,
    val label: String,
    val unselectedIcon: Int,
    val selectedIcon: Int
)

val tabs = listOf(
    NavItem(
        label = "Schedule",
        unselectedIcon = R.drawable.ic_schedule,
        selectedIcon = R.drawable.ic_schedule_filled,
        screen = ScoreScreens.Home,
    ),
    NavItem(
        label = "Highlights",
        unselectedIcon = R.drawable.ic_nav_star,
        selectedIcon = R.drawable.ic_nav_star_filled,
        screen = ScoreScreens.HighlightsScreen,
    ),
    NavItem(
        label = "Scores",
        unselectedIcon = R.drawable.ic_scores,
        selectedIcon = R.drawable.ic_scores_filled,
        screen = ScoreScreens.ScoresScreen,
    ),
    NavItem(
        label = "Profile",
        unselectedIcon = R.drawable.profile_person,
        selectedIcon = R.drawable.profile_person,
        screen = ScoreScreens.ProfileScreen,
    ),
)
