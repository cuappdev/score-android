package com.cornellappdev.score.model

import com.apollographql.apollo.ApolloCall
import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.ApolloResponse
import com.apollographql.apollo.api.Operation
import com.apollographql.apollo.api.http.HttpHeader
import com.cornellappdev.score.auth.AuthRepository
import com.cornellappdev.score.auth.InvalidSessionException
import com.cornellappdev.score.auth.isSessionRejected
import com.example.score.AccountProfileQuery
import com.example.score.AddBookmarkedHighlightMutation
import com.example.score.AddFavoriteTeamMutation
import com.example.score.RemoveBookmarkedHighlightMutation
import com.example.score.RemoveFavoriteTeamMutation
import com.cornellappdev.score.util.outputFormatter
import com.cornellappdev.score.util.parseIsoDateToLocalDateOrNull
import com.example.score.fragment.AccountHighlight
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class AccountRepository
@Inject
constructor(
    private val client: ApolloClient,
    private val auth: AuthRepository,
    private val preferences: OnboardingPreferencesRepository,
) {
    private val favoritesMutex = Mutex()

    suspend fun fetchProfile(): ProfileData {
        val data = client.query(AccountProfileQuery()).executeAuthorized()
        val favorites =
            data.me.favoriteTeams.filterNotNull().mapNotNull {
                val sport = sportFromBackend(it.sport) ?: return@mapNotNull null
                val gender =
                    when (it.gender) {
                        "Mens" -> GenderDivision.MALE
                        "Womens" -> GenderDivision.FEMALE
                        else -> return@mapNotNull null
                    }
                ProfileFavorite(sport, gender)
            }
        preferences.saveFavoriteSports(favorites.toSet())
        return ProfileData(
            name = data.me.name.orEmpty(),
            favorites = favorites,
            bookmarks =
                data.myBookmarkedHighlights.orEmpty().filterNotNull().mapNotNull {
                    it.accountHighlight.toHighlight()
                },
            bookmarkedHighlightIds = data.me.bookmarkedHighlightIds.filterNotNull().toSet(),
        )
    }

    // Read the server first so retries and partially completed saves converge to the chosen set.
    suspend fun saveFavorites(favorites: Set<ProfileFavorite>) =
        favoritesMutex.withLock {
            val current = fetchProfile().favorites.toSet()
            for (favorite in current - favorites) {
                val removed =
                    client
                        .mutation(
                            RemoveFavoriteTeamMutation(
                                favorite.backendGender,
                                favorite.sport.backendName,
                            )
                        )
                        .executeAuthorized()
                check(removed.removeFavoriteTeam?.success == true)
            }
            for (favorite in favorites - current) {
                val added =
                    client
                        .mutation(
                            AddFavoriteTeamMutation(
                                favorite.backendGender,
                                favorite.sport.backendName,
                            )
                        )
                        .executeAuthorized()
                check(added.addFavoriteTeam?.success == true)
            }
            preferences.saveFavoriteSports(favorites)
        }

    suspend fun setBookmark(id: String, bookmarked: Boolean) {
        val success =
            if (bookmarked) {
                client
                    .mutation(AddBookmarkedHighlightMutation(id))
                    .executeAuthorized()
                    .addBookmarkedHighlight
                    ?.success
            } else {
                client
                    .mutation(RemoveBookmarkedHighlightMutation(id))
                    .executeAuthorized()
                    .removeBookmarkedHighlight
                    ?.success
            }
        check(success == true)
    }

    /**
     * Executes this call with the account's access token and returns its checked data. If the
     * server rejects the token, the session is cleared so the user can sign in again.
     */
    private suspend fun <D : Operation.Data> ApolloCall<D>.executeAuthorized(): D {
        val token = checkNotNull(auth.getValidAccessToken()) { "Sign in to manage your account" }
        val response = httpHeaders(listOf(HttpHeader("Authorization", "Bearer $token"))).execute()
        if (response.isSessionRejected()) {
            auth.invalidateSession(token)
            throw InvalidSessionException()
        }
        return response.checkedData()
    }
}

private fun <T : Operation.Data> ApolloResponse<T>.checkedData(): T {
    exception?.let { throw it }
    check(errors.isNullOrEmpty()) { "Account request failed" }
    return checkNotNull(data) { "Missing account response" }
}

private val ProfileFavorite.backendGender: String
    get() = if (gender == GenderDivision.FEMALE) "Womens" else "Mens"

private val Sport.backendName: String
    get() =
        when (this) {
            Sport.ROWING_HEAVYWEIGHT -> "Rowing - Heavyweight"
            Sport.ROWING_LIGHTWEIGHT -> "Rowing - Lightweight"
            Sport.SWIM_DIVE -> "Swimming & Diving"
            Sport.TRACK_FIELD -> "Track & Field"
            else -> displayName
        }

private fun sportFromBackend(name: String): Sport? =
    Sport.entries.find {
        it.backendName.equals(name.trim(), ignoreCase = true) ||
                it.displayName.equals(name.trim(), ignoreCase = true)
    }

private fun AccountHighlight.toHighlight(): HighlightData.Video? {
    val sport = sportFromBackend(sportsType.orEmpty())
    val date = parseIsoDateToLocalDateOrNull(publishedAt)
    return HighlightData.Video(
        VideoHighlightData(
            title = title,
            thumbnailImageUrl = thumbnail,
            videoUrl = url,
            date = date,
            dateString = date?.format(outputFormatter) ?: "-/-/-",
            sport = sport,
            gender =
                when {
                    title.contains("women", ignoreCase = true) -> GenderDivision.FEMALE
                    title.contains("men", ignoreCase = true) -> GenderDivision.MALE
                    else -> sport?.gender ?: GenderDivision.ALL
                },
            duration = duration,
            id = id ?: return null,
        )
    )
}
