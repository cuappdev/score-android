package com.cornellappdev.score

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.cornellappdev.score.auth.AuthState
import com.cornellappdev.score.auth.AuthStatusOverlay
import com.cornellappdev.score.auth.AuthViewModel
import com.cornellappdev.score.auth.OnboardingStage
import com.cornellappdev.score.auth.toWelcomeName
import com.cornellappdev.score.nav.root.RootNavigation
import com.cornellappdev.score.screen.OnboardingScreen
import com.cornellappdev.score.screen.OnboardingSequence
import com.cornellappdev.score.theme.CrimsonPrimary

@Composable
fun ScoreApp(modifier: Modifier = Modifier, authViewModel: AuthViewModel = hiltViewModel()) {
    val authState by authViewModel.authState.collectAsStateWithLifecycle()
    val signInState by authViewModel.signInState.collectAsStateWithLifecycle()
    val onboardingState by authViewModel.onboardingState.collectAsStateWithLifecycle()
    val mainNavController = rememberNavController()
    val activity = checkNotNull(LocalActivity.current)
    val signedInState = authState as? AuthState.SignedIn
    val signedInUser = signedInState?.user
    val signedIn = signedInState != null

    Box(modifier.fillMaxSize().background(Color.White)) {
        when {
            authState == AuthState.Loading ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CrimsonPrimary)
                }
            signedInState != null && signedInState.onboardingStage != OnboardingStage.COMPLETE ->
                key(signedInState.user.id) {
                    OnboardingSequence(
                        stage = signedInState.onboardingStage,
                        displayName = signedInState.user.name,
                        onProfileComplete = {
                            authViewModel.completeOnboardingStep(OnboardingStage.PROFILE)
                        },
                        onOnboardingComplete = {
                            authViewModel.completeOnboardingStep(OnboardingStage.SPORTS)
                        },
                    )
                }
            signedIn || onboardingState.welcomeCompleted ->
                RootNavigation(
                    navController = mainNavController,
                    onSignIn = { authViewModel.signIn(activity) },
                    welcomeName = signedInUser?.toWelcomeName(),
                    isLoggedIn = signedIn,
                )
            else ->
                OnboardingScreen(
                    onSignUp = { authViewModel.signIn(activity) },
                    onLogIn = { authViewModel.signIn(activity) },
                    onLater = authViewModel::skipSignIn,
                )
        }
        AuthStatusOverlay(signInState, authViewModel::dismissError)
    }
}
