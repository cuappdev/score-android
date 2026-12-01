package com.cornellappdev.score.viewmodel

import com.cornellappdev.score.model.ProfileFavorite
import com.cornellappdev.score.model.favoriteSelections
import com.cornellappdev.score.model.matchesTeam
import com.cornellappdev.score.model.ApiResponse
import com.cornellappdev.score.model.GameCardData
import com.cornellappdev.score.model.GenderDivision
import com.cornellappdev.score.model.OnboardingPreferencesRepository
import com.cornellappdev.score.model.ScoreRepository
import com.cornellappdev.score.model.Sport
import com.cornellappdev.score.model.SportSelection
import com.cornellappdev.score.model.map
import com.cornellappdev.score.model.toGameCardData
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject

data class PastGamesUiState(
    val selectedGender: GenderDivision,
    val sportSelect: SportSelection,
    val selectionList: List<SportSelection>,
    val favoriteTeams: Set<ProfileFavorite> = emptySet(),
    val favoriteSports: Set<Sport> = emptySet(),
    val loadedState: ApiResponse<List<GameCardData>>
) {
    //TODO: refactor filters to use flows - not best practice to expose original games list to the view
    val filteredGames: List<GameCardData>
        get() = when (loadedState) {
            is ApiResponse.Success -> {
                loadedState.data.filter { game ->
                    val matchesGender = when (selectedGender) {
                        GenderDivision.ALL -> true
                        GenderDivision.FAVORITES -> if (favoriteSports.isNotEmpty()) {
                            favoriteTeams.matchesTeam(game.sport, game.gender)
                        } else {
                            true
                        }

                        else -> game.gender == selectedGender.displayName
                    }
                    val matchesSport = (sportSelect is SportSelection.All ||
                            (sportSelect is SportSelection.SportSelect && game.sport == sportSelect.sport.displayName))
                    matchesGender && matchesSport
                }
            }

            ApiResponse.Loading -> emptyList()
            ApiResponse.Error -> emptyList()
        }
    val pastGames: List<GameCardData>
        get() = filteredGames.take(3)
}

@HiltViewModel
class PastGamesViewModel @Inject constructor(
    private val scoreRepository: ScoreRepository,
    preferencesRepository: OnboardingPreferencesRepository
) : BaseViewModel<PastGamesUiState>(
    PastGamesUiState(
        selectedGender = GenderDivision.FAVORITES,
        sportSelect = SportSelection.All,
        selectionList = Sport.getSportSelectionList(GenderDivision.FAVORITES),
        favoriteTeams = preferencesRepository.getFavoriteSports(),
        favoriteSports = preferencesRepository.getFavoriteSportNames()
            .mapNotNull { runCatching { Sport.valueOf(it) }.getOrNull() }
            .toSet(),
        loadedState = ApiResponse.Loading
    )
) {
    init {
        asyncCollect(preferencesRepository.favorites) { favorites ->
            applyMutation {
                val sports = favorites.map { it.sport }.toSet()
                val selections = selectionListFor(
                    selectedGender, favorites,
                    (loadedState as? ApiResponse.Success)?.data.orEmpty()
                )
                copy(
                    favoriteTeams = favorites,
                    favoriteSports = sports,
                    selectionList = selections,
                    sportSelect = sportSelect.takeIf { it in selections } ?: SportSelection.All
                )
            }
        }
        asyncCollect(scoreRepository.upcomingGamesFlow) { response ->
            applyMutation {
                val loadedState = response.map { list ->
                    list.map { game ->
                        game.toGameCardData()
                    }.filter { game ->
                        game.date?.isBefore(LocalDate.now()) ?: false
                    }.sortedByDescending { it.date }
                }
                val pastGames = (loadedState as? ApiResponse.Success)?.data.orEmpty()
                copy(
                    loadedState = loadedState,
                    selectionList = selectionListFor(selectedGender, favoriteTeams, pastGames)
                )
            }
        }
    }

    fun onGenderSelected(gender: GenderDivision) {
        applyMutation {
            copy(
                selectedGender = gender,
                sportSelect = SportSelection.All,
                selectionList = selectionListFor(
                    gender,
                    favoriteTeams,
                    (loadedState as? ApiResponse.Success)?.data.orEmpty()
                ),
            )
        }
    }

    fun onSportSelected(sport: SportSelection) {
        applyMutation {
            copy(
                sportSelect = sport
            )
        }
    }

    fun onRefresh() {
        applyMutation { copy(loadedState = ApiResponse.Loading) }

        scoreRepository.fetchGames()
    }

    private fun selectionListFor(
        gender: GenderDivision,
        favorites: Set<ProfileFavorite>,
        pastGames: List<GameCardData>
    ): List<SportSelection> {
        val mostRecentGameBySport = pastGames
            .groupBy { it.sport }
            .mapValues { (_, games) -> games.mapNotNull { it.date }.maxOrNull() }

        return favoriteSelections(Sport.getSportSelectionList(gender), gender, favorites).sortedWith(
            compareBy<SportSelection> { if (it is SportSelection.All) 0 else 1 }
                .thenByDescending { selection ->
                    (selection as? SportSelection.SportSelect)
                        ?.sport
                        ?.displayName
                        ?.let(mostRecentGameBySport::get)
                        ?: LocalDate.MIN
                }
        )
    }
}