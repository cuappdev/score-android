package com.cornellappdev.score.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cornellappdev.score.R
import com.cornellappdev.score.auth.AuthRepository
import com.cornellappdev.score.auth.AuthState
import com.cornellappdev.score.auth.GoogleSignInClient
import com.cornellappdev.score.auth.SignInState
import com.cornellappdev.score.auth.tryMarkBusy
import com.cornellappdev.score.model.AccountRepository
import com.cornellappdev.score.model.HighlightData
import com.cornellappdev.score.model.OnboardingPreferencesRepository
import com.cornellappdev.score.model.ProfileData
import com.cornellappdev.score.model.ProfileFavorite
import com.cornellappdev.score.screen.ProfilePicture
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AccountViewModel
@Inject
constructor(
    private val accounts: AccountRepository,
    private val auth: AuthRepository,
    private val google: GoogleSignInClient,
    private val preferences: OnboardingPreferencesRepository,
) : ViewModel() {
    private val _profile = MutableStateFlow(ProfileData("Guest", emptyList(), emptyList()))
    val profile = _profile.asStateFlow()
    private val _status = MutableStateFlow(SignInState())
    val status = _status.asStateFlow()
    val authState = auth.authState

    init {
        viewModelScope.launch {
            preferences.favorites.collect { favorites ->
                _profile.value = _profile.value.copy(favorites = favorites.toList())
            }
        }
        viewModelScope.launch {
            auth.authState.collectLatest { state ->
                _profile.value = ProfileData("Guest", preferences.getFavoriteSports().toList(), emptyList())
                if (state == AuthState.SignedOut) accounts.resetFavoriteSync()
                if (state is AuthState.SignedIn) {
                    _profile.value = _profile.value.copy(name = state.user.name)
                    refreshInBackground()
                }
            }
        }
    }

    fun refreshAccount() {
        if (auth.authState.value is AuthState.SignedIn) {
            viewModelScope.launch { refreshInBackground() }
        }
    }

    fun profilePicture(): ProfilePicture =
        ProfilePicture.entries.find { it.name == preferences.getProfilePicture() }
            ?: ProfilePicture.BLANK

    fun saveProfilePicture(picture: ProfilePicture) {
        preferences.saveProfilePicture(picture.name)
    }

    fun saveFavorites(favorites: List<ProfileFavorite>) = runAction {
        if (auth.authState.value !is AuthState.SignedIn) {
            preferences.saveFavoriteSports(favorites.toSet())
            return@runAction
        }
        try {
            accounts.saveFavorites(favorites.toSet())
        } finally {
            // Also reconcile after a partial save; the next attempt can safely retry.
            refresh()
        }
    }

    fun toggleBookmark(highlight: HighlightData) = runAction {
        val id = (highlight as? HighlightData.Video)?.data?.id ?: return@runAction
        accounts.setBookmark(id, id !in _profile.value.bookmarkedHighlightIds)
        refresh()
    }

    fun signOut() = runAction {
        auth.signOut()
        google.signOut()
    }

    fun deleteAccount() = runAction {
        auth.deleteAccount()
        google.signOut()
    }

    fun dismissError() {
        _status.value = _status.value.copy(error = null)
    }

    private suspend fun refresh() {
        _profile.value = accounts.syncFavorites()
    }

    /**
     * Refreshes the profile without holding the busy flag, so it never blocks or releases a user
     * action. A failure is only reported when no user action is running.
     */
    private suspend fun refreshInBackground() {
        try {
            refresh()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e("AccountViewModel", "Account refresh failed", error)
            _status.update {
                if (it.busy) it else it.copy(error = R.string.account_request_failed)
            }
        }
    }

    /**
     * Runs a user action while holding the busy flag. The busy overlay blocks input until it
     * finishes, so a call made while another action holds the flag is dropped.
     */
    private fun runAction(action: suspend () -> Unit) {
        if (!_status.tryMarkBusy()) return
        viewModelScope.launch {
            try {
                action()
                _status.value = SignInState()
            } catch (error: CancellationException) {
                _status.value = SignInState()
                throw error
            } catch (error: Exception) {
                Log.e("AccountViewModel", "Account request failed", error)
                _status.value = SignInState(error = R.string.account_request_failed)
            }
        }
    }
}
