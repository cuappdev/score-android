package com.cornellappdev.score.auth

import android.app.Activity
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cornellappdev.score.R
import com.cornellappdev.score.model.OnboardingPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SignInState(val busy: Boolean = false, val error: Int? = null)

data class OnboardingState(val welcomeCompleted: Boolean, val profileSetupCompleted: Boolean)

@HiltViewModel
class AuthViewModel
@Inject
constructor(
    private val authRepository: AuthRepository,
    private val googleSignInClient: GoogleSignInClient,
    private val onboardingPreferences: OnboardingPreferencesRepository,
) : ViewModel() {
    private companion object {
        const val TAG = "AuthViewModel"
    }

    val authState = authRepository.authState
    private val _signInState = MutableStateFlow(SignInState(busy = true))
    val signInState = _signInState.asStateFlow()

    private val _onboardingState =
        MutableStateFlow(
            OnboardingState(
                welcomeCompleted = onboardingPreferences.isOnboardingCompleted(),
                profileSetupCompleted = onboardingPreferences.isProfileSetupCompleted(),
            )
        )
    val onboardingState = _onboardingState.asStateFlow()

    fun skipSignIn() {
        onboardingPreferences.markOnboardingCompleted()
        _onboardingState.value = _onboardingState.value.copy(welcomeCompleted = true)
    }

    fun completeOnboarding() {
        onboardingPreferences.markProfileSetupCompleted()
        _onboardingState.value =
            OnboardingState(welcomeCompleted = true, profileSetupCompleted = true)
    }

    init {
        viewModelScope.launch {
            Log.d(TAG, "Restoring saved Score session")
            authRepository.restoreSession()
            Log.d(
                TAG,
                "Session restoration complete; signedIn=${authRepository.authState.value is AuthState.SignedIn}",
            )
            _signInState.value = SignInState()
        }
    }

    fun signIn(activity: Activity) {
        if (!tryMarkBusy()) return
        if (!activity.hasInternetConnection()) {
            _signInState.value = SignInState(error = R.string.auth_no_internet)
            return
        }
        viewModelScope.launch {
            try {
                Log.i(TAG, "Google sign-in started")
                val identity = googleSignInClient.signIn(activity)
                Log.i(TAG, "Google/Firebase sign-in completed; starting backend authentication")
                authRepository.signIn(identity)
                Log.i(TAG, "Backend authentication completed; Score session saved")
                _signInState.value = SignInState()
            } catch (error: GetCredentialCancellationException) {
                Log.w(TAG, "Google credential flow was cancelled: ${error.message}", error)
                _signInState.value =
                    SignInState(
                        error =
                            if (activity.hasInternetConnection()) {
                                R.string.auth_sign_in_incomplete
                            } else {
                                R.string.auth_no_internet
                            }
                    )
            } catch (_: NoCredentialException) {
                Log.w(TAG, "No Google account is available for sign-in")
                _signInState.value =
                    SignInState(
                        error =
                            if (activity.hasInternetConnection()) {
                                R.string.auth_no_google_account
                            } else {
                                R.string.auth_no_internet
                            }
                    )
            } catch (_: CornellAccountRequiredException) {
                Log.w(TAG, "Google sign-in rejected: account is not a Cornell account")
                _signInState.value = SignInState(error = R.string.auth_cornell_required)
            } catch (error: CancellationException) {
                Log.i(TAG, "Sign-in coroutine was cancelled")
                _signInState.value = SignInState()
                throw error
            } catch (error: Exception) {
                Log.e(
                    TAG,
                    "Sign-in failed (${error.javaClass.simpleName}): ${error.message}",
                    error,
                )
                _signInState.value =
                    SignInState(
                        error =
                            if (activity.hasInternetConnection()) {
                                R.string.auth_sign_in_failed
                            } else {
                                R.string.auth_no_internet
                            }
                    )
                try {
                    googleSignInClient.signOut()
                } catch (cleanupError: CancellationException) {
                    throw cleanupError
                } catch (cleanupError: Exception) {
                    Log.w(TAG, "Could not clear Google credential state", cleanupError)
                }
            }
        }
    }

    fun completeOnboardingStep(stage: OnboardingStage) {
        if (!tryMarkBusy()) return
        viewModelScope.launch {
            try {
                authRepository.completeOnboardingStep(stage)
                if (stage == OnboardingStage.SPORTS) completeOnboarding()
                _signInState.value = SignInState()
            } catch (error: CancellationException) {
                _signInState.value = SignInState()
                throw error
            } catch (error: Exception) {
                Log.e(TAG, "Could not save onboarding progress", error)
                _signInState.value = SignInState(error = R.string.auth_onboarding_save_failed)
            }
        }
    }

    /** Atomically claims the busy flag; returns false if another operation already holds it. */
    private fun tryMarkBusy(): Boolean {
        while (true) {
            val current = _signInState.value
            if (current.busy) return false
            if (_signInState.compareAndSet(current, SignInState(busy = true))) return true
        }
    }

    private fun Activity.hasInternetConnection(): Boolean {
        val connectivity = getSystemService(ConnectivityManager::class.java)
        return connectivity
            ?.getNetworkCapabilities(connectivity.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    }

    fun dismissError() {
        _signInState.value = _signInState.value.copy(error = null)
    }
}
