package com.cornellappdev.score.model

/** Profile data loaded from the authenticated account. */
data class ProfileData(
    val name: String,
    val favorites: List<ProfileFavorite>,
    val bookmarks: List<HighlightData>,
    val bookmarkedHighlightIds: Set<String> = emptySet()
)

/** A favorite identifies a sport and division, allowing both golf teams to appear separately. */
data class ProfileFavorite(val sport: Sport, val gender: GenderDivision) {
    val storageKey: String get() = "${sport.name}:${gender.name}"

    companion object {
        fun fromStorageKey(key: String): ProfileFavorite? {
            val parts = key.split(':', limit = 2)
            if (parts.size != 2) return null
            val sport = runCatching { Sport.valueOf(parts[0]) }.getOrNull() ?: return null
            val gender = runCatching { GenderDivision.valueOf(parts[1]) }.getOrNull()
                ?: return null
            if (gender == GenderDivision.ALL) return null
            return ProfileFavorite(sport, gender)
        }
    }
}

val availableFavoriteSports = setOf(
    Sport.BASKETBALL, Sport.ICE_HOCKEY, Sport.LACROSSE, Sport.SOCCER,
    Sport.FIELD_HOCKEY, Sport.BASEBALL, Sport.FOOTBALL
)

val ProfileFavorite.isAvailable: Boolean
    get() = sport in availableFavoriteSports &&
        gender in listOf(GenderDivision.MALE, GenderDivision.FEMALE) &&
        (sport.gender == GenderDivision.ALL || sport.gender == gender)

fun favoriteSelections(
    selections: List<SportSelection>, gender: GenderDivision, favorites: Set<ProfileFavorite>
): List<SportSelection> = selections.filter {
    gender != GenderDivision.FAVORITES || favorites.isEmpty() ||
        it is SportSelection.All ||
        (it is SportSelection.SportSelect && favorites.any { favorite -> favorite.sport == it.sport })
}

fun Set<ProfileFavorite>.matchesTeam(sport: String, gender: String): Boolean =
    any { it.sport.displayName == sport && it.gender.displayName == gender }
