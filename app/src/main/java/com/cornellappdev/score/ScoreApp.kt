package com.cornellappdev.score

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cornellappdev.score.auth.AuthState
import com.cornellappdev.score.auth.AuthStatusOverlay
import com.cornellappdev.score.auth.AuthViewModel
import com.cornellappdev.score.nav.root.RootNavigation
import com.cornellappdev.score.screen.OnboardingSequence
import com.cornellappdev.score.theme.CrimsonPrimary
import com.cornellappdev.score.util.toWelcomeName

@Composable
fun ScoreApp(modifier: Modifier = Modifier, authViewModel: AuthViewModel = hiltViewModel()) {
    val authState by authViewModel.authState.collectAsStateWithLifecycle()
    val signInState by authViewModel.signInState.collectAsStateWithLifecycle()
    val onboardingState by authViewModel.onboardingState.collectAsStateWithLifecycle()
    val activity = checkNotNull(LocalActivity.current)
    val signedInUser = (authState as? AuthState.SignedIn)?.user
    val signedIn = signedInUser != null
    val showMainApp =
        if (signedIn) {
            onboardingState.profileSetupCompleted
        } else {
            onboardingState.welcomeCompleted
        }

    Box(modifier.fillMaxSize().background(Color.White)) {
        when {
            authState == AuthState.Loading ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CrimsonPrimary)
                }
            showMainApp -> RootNavigation(
                welcomeName = signedInUser?.toWelcomeName(),
                isLoggedIn = signedIn,
            )
            else ->
                OnboardingSequence(
                    signedIn = signedIn,
                    onSignIn = { authViewModel.signIn(activity) },
                    onSkipSignIn = authViewModel::skipSignIn,
                    onOnboardingComplete = authViewModel::completeOnboarding,
                )
        }
        AuthStatusOverlay(signInState, authViewModel::dismissError)
    }
}
