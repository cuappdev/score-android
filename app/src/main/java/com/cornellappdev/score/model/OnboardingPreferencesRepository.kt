package com.cornellappdev.score.model

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class OnboardingPreferencesRepository internal constructor(
    private val preferences: SharedPreferences
) {
    @Inject constructor(@ApplicationContext context: Context) : this(
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    )

    private val mutableFavorites = MutableStateFlow(getFavoriteSports())
    val favorites = mutableFavorites.asStateFlow()

    fun isOnboardingCompleted(): Boolean =
        preferences.getBoolean(KEY_ONBOARDING_COMPLETED, false)

    fun markOnboardingCompleted() {
        preferences.edit {
            putBoolean(KEY_ONBOARDING_COMPLETED, true)
        }
    }

    fun isProfileSetupCompleted(): Boolean =
        preferences.getBoolean(
            KEY_PROFILE_SETUP_COMPLETED,
            isOnboardingCompleted() &&
                preferences.contains(KEY_ONBOARDING_PROFILE_PICTURE) &&
                preferences.contains(KEY_ONBOARDING_FAVORITE_SPORTS)
        )

    fun markProfileSetupCompleted() {
        preferences.edit {
            putBoolean(KEY_PROFILE_SETUP_COMPLETED, true)
            putBoolean(KEY_ONBOARDING_COMPLETED, true)
        }
    }

    fun getFavoriteSports(): Set<ProfileFavorite> =
        preferences.getStringSet(KEY_ONBOARDING_FAVORITE_SPORTS, emptySet())
            .orEmpty()
            .mapNotNull { ProfileFavorite.fromStorageKey(it) }
            .filter { it.isAvailable }
            .toSet()

    fun saveFavoriteSports(favorites: Set<ProfileFavorite>) {
        val available = favorites.filter { it.isAvailable }.toSet()
        preferences.edit {
            putStringSet(KEY_ONBOARDING_FAVORITE_SPORTS, available.map { it.storageKey }.toSet())
        }
        mutableFavorites.value = available
    }

    fun getProfilePicture(): String? =
        preferences.getString(KEY_ONBOARDING_PROFILE_PICTURE, null)

    fun saveProfilePicture(pictureName: String) {
        preferences.edit {
            putString(KEY_ONBOARDING_PROFILE_PICTURE, pictureName)
        }
    }

    fun clearAccountPreferences() {
        preferences.edit {
            remove(KEY_ONBOARDING_FAVORITE_SPORTS)
            remove(KEY_ONBOARDING_PROFILE_PICTURE)
        }
        mutableFavorites.value = emptySet()
    }

    private companion object {
        const val PREFERENCES_NAME = "score_app_preferences"
        const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        const val KEY_PROFILE_SETUP_COMPLETED = "profile_setup_completed"
        const val KEY_ONBOARDING_PROFILE_PICTURE = "onboarding_profile_picture"
        const val KEY_ONBOARDING_FAVORITE_SPORTS = "onboarding_favorite_sports"
    }
}
