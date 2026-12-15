package com.cornellappdev.score.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.cornellappdev.score.R
import com.cornellappdev.score.components.onboarding.HomeScreenFavoritesInfoBanner
import com.cornellappdev.score.model.GameFilter
import com.cornellappdev.score.model.SportSelection
import com.cornellappdev.score.theme.CrimsonPrimary
import com.cornellappdev.score.theme.GrayMedium
import com.cornellappdev.score.theme.Style.labelsMedium
import com.cornellappdev.score.theme.Style.labelsNormal
import com.cornellappdev.score.theme.White
import com.cornellappdev.score.util.sportSelectionList

@Composable
fun SportSelectorHeader(
    sports: List<SportSelection>,
    selectedFilter: GameFilter,
    selectedSport: SportSelection,
    onFilterSelected: (GameFilter) -> Unit,
    onSportSelected: (SportSelection) -> Unit,
    toProfile: () -> Unit,
    modifier: Modifier = Modifier,
    showFavoritesInfoBanner: Boolean = false
) {
    val showSports = sports.isNotEmpty() &&
            (selectedFilter != GameFilter.FAVORITES || sports.any { it is SportSelection.SportSelect })
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(color = White),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GameFilterSelector(
            selectedFilter = selectedFilter,
            onFilterSelected = onFilterSelected
        )
        if (showFavoritesInfoBanner || showSports) {
            Spacer(Modifier.height(16.dp))
        }
        if (showFavoritesInfoBanner) {
            HomeScreenFavoritesInfoBanner(toProfile)
        }
        if (!showFavoritesInfoBanner && showSports) {
            LazyRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                items(sports) { selection ->
                    when (selection) {
                        SportSelection.All -> {
                            SportSelector(
                                empty = painterResource(R.drawable.ic_all),
                                filled = painterResource(R.drawable.ic_all_filled),
                                option = stringResource(R.string.all),
                                enabled = selectedSport == SportSelection.All
                            ) {
                                onSportSelected(selection)
                            }
                        }

                        is SportSelection.SportSelect -> {
                            val sport = selection.sport
                            SportSelector(
                                empty = painterResource(sport.emptyIcon),
                                filled = painterResource(sport.filledIcon),
                                option = sport.displayName,
                                enabled = selectedSport == selection
                            ) {
                                onSportSelected(selection)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SportSelector(
    empty: Painter,
    filled: Painter,
    option: String,
    enabled: Boolean,
    onSelect: () -> Unit
) {
    Column(
        modifier = Modifier
            .clickable(onClick = {
                onSelect()
            })
            .sizeIn(minWidth = 56.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = if (enabled) filled else empty,
            contentDescription = "Sport Icon",
            modifier = Modifier
                .padding(1.dp)
                .width(24.dp)
                .height(24.dp)
        )
        Text(
            text = option,
            style = if (enabled) labelsMedium else labelsNormal,
            color = if (enabled) CrimsonPrimary else GrayMedium
        )
    }
}

@Preview
@Composable
private fun PreviewSportSelectorHeader() = ScorePreview {
    var selectedOption by remember { mutableStateOf(GameFilter.FAVORITES) }
    var selectedSport: SportSelection by remember { mutableStateOf(SportSelection.All) }

    SportSelectorHeader(
        sports = sportSelectionList,
        selectedFilter = selectedOption,
        selectedSport = selectedSport,
        onFilterSelected = { selectedOption = it },
        onSportSelected = { selectedSport = it },
        toProfile = {},
        showFavoritesInfoBanner = true
    )
}

@Preview
@Composable
private fun PreviewSportSelectorHeaderNoInfoBanner() = ScorePreview {
    var selectedOption by remember { mutableStateOf(GameFilter.ALL) }
    var selectedSport: SportSelection by remember { mutableStateOf(SportSelection.All) }

    SportSelectorHeader(
        sports = sportSelectionList,
        selectedFilter = selectedOption,
        selectedSport = selectedSport,
        onFilterSelected = { selectedOption = it },
        onSportSelected = { selectedSport = it },
        toProfile = {},
        showFavoritesInfoBanner = false
    )
}
