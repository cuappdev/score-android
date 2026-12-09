package com.cornellappdev.score.viewmodel

import androidx.lifecycle.viewModelScope
import com.cornellappdev.score.R
import com.cornellappdev.score.auth.SignInState
import com.cornellappdev.score.model.AccountRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModel
import com.cornellappdev.score.model.OnboardingPreferencesRepository
import com.cornellappdev.score.model.ProfileFavorite
import com.cornellappdev.score.screen.ProfilePicture
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class OnboardingSequenceViewModel
@Inject
constructor(
    private val onboardingPreferencesRepository: OnboardingPreferencesRepository,
    private val accounts: AccountRepository,
) :
    ViewModel() {
    private val _status = MutableStateFlow(SignInState())
    val status = _status.asStateFlow()

    fun dismissError() { _status.value = _status.value.copy(error = null) }

    fun getFavoriteSports(): List<ProfileFavorite> =
        onboardingPreferencesRepository.getFavoriteSports().toList()

    fun getProfilePicture(): ProfilePicture =
        ProfilePicture.entries.find {
            it.name == onboardingPreferencesRepository.getProfilePicture()
        } ?: ProfilePicture.BLANK

    fun saveProfilePicture(pictureName: String) {
        onboardingPreferencesRepository.saveProfilePicture(pictureName)
    }

    fun saveFavoriteSports(favorites: Set<ProfileFavorite>, onSaved: () -> Unit) {
        if (_status.value.busy) return
        _status.value = SignInState(busy = true)
        viewModelScope.launch {
            try {
                accounts.saveFavorites(favorites)
                _status.value = SignInState()
                onSaved()
            } catch (error: CancellationException) {
                _status.value = SignInState()
                throw error
            } catch (_: Exception) {
                _status.value = SignInState(error = R.string.account_request_failed)
            }
        }
    }
}
