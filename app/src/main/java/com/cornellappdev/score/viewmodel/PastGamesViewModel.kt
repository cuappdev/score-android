package com.cornellappdev.score.viewmodel

import com.cornellappdev.score.model.ApiResponse
import com.cornellappdev.score.model.GameCardData
import com.cornellappdev.score.model.GameFilter
import com.cornellappdev.score.model.OnboardingPreferencesRepository
import com.cornellappdev.score.model.ProfileFavorite
import com.cornellappdev.score.model.ScoreRepository
import com.cornellappdev.score.model.Sport
import com.cornellappdev.score.model.SportSelection
import com.cornellappdev.score.model.map
import com.cornellappdev.score.model.toGameCardData
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject

data class PastGamesUiState(
    val selectedFilter: GameFilter,
    val sportSelect: SportSelection,
    val selectionList: List<SportSelection>,
    val favoriteSports: Set<ProfileFavorite> = emptySet(),
    val loadedState: ApiResponse<List<GameCardData>>
) {
    //TODO: refactor filters to use flows - not best practice to expose original games list to the view
    val filteredGames: List<GameCardData>
        get() = when (loadedState) {
            is ApiResponse.Success -> {
                loadedState.data.filter { game ->
                    val matchesGender = when (selectedFilter) {
                        GameFilter.ALL -> true
                        GameFilter.FAVORITES -> if (favoriteSports.isNotEmpty()) {
                            favoriteSports.any { favorite ->
                                game.sport == favorite.sport.displayName &&
                                        game.gender == favorite.gender.displayName
                            }
                        } else {
                            true
                        }

                        else -> game.gender == selectedFilter.displayName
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
        selectedFilter = GameFilter.FAVORITES,
        sportSelect = SportSelection.All,
        selectionList = Sport.getSportSelectionList(filter = GameFilter.FAVORITES),
        favoriteSports = preferencesRepository.getFavoriteSports(),
        loadedState = ApiResponse.Loading
    )
) {
    init {
        asyncCollect(preferencesRepository.favorites) { favorites ->
            applyMutation {
                val selections = Sport.getSortedSportSelectionList(
                    filter = selectedFilter,
                    favorites = favorites,
                    games = (loadedState as? ApiResponse.Success)?.data.orEmpty(),
                    newestFirst = true
                )
                copy(
                    favoriteSports = favorites,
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
                    selectionList = Sport.getSortedSportSelectionList(
                        filter = selectedFilter,
                        favorites = favoriteSports,
                        games = pastGames,
                        newestFirst = true
                    )
                )
            }
        }
    }

    fun onFilterSelected(filter: GameFilter) {
        applyMutation {
            val newSelectionList = Sport.getSortedSportSelectionList(
                filter = filter,
                favorites = favoriteSports,
                games = (loadedState as? ApiResponse.Success)?.data.orEmpty(),
                newestFirst = true
            )
            copy(
                selectedFilter = filter,
                selectionList = newSelectionList,
                sportSelect = if (
                    sportSelect is SportSelection.All || sportSelect in newSelectionList
                ) {
                    sportSelect
                } else {
                    SportSelection.All
                }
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
}