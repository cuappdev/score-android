package com.cornellappdev.score.components.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.cornellappdev.score.R
import com.cornellappdev.score.theme.GradientDarkRed
import com.cornellappdev.score.theme.GradientLightRed
import com.cornellappdev.score.theme.Style.bodySemibold
import com.cornellappdev.score.theme.Style.labelsMedium
import com.cornellappdev.score.theme.Style.labelsNormal

@Composable
fun HomeScreenFavoritesInfoBanner(
    toProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gradientRed = Brush.horizontalGradient(0f to GradientLightRed, 1000f to GradientDarkRed)
    Row(
        modifier = modifier
            .clip(shape = RoundedCornerShape(12.dp))
            .fillMaxWidth()
            .background(gradientRed)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = stringResource(R.string.fav_info_banner_showing_all_sports),
                style = bodySemibold,
                color = Color.White
            )
            Text(
                text = stringResource(R.string.fav_info_banner_select_fav_sports),
                style = labelsNormal,
                color = Color.White
            )
        }
        GoToProfileButton(toProfile)
    }
}

@Composable
private fun GoToProfileButton(
    toProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(shape = RoundedCornerShape(100.dp))
            .border(width = 1.dp, color = Color.White, shape = RoundedCornerShape(100.dp))
            .background(shape = RoundedCornerShape(100.dp), color = Color.Transparent)
            .clickable(onClick = toProfile)
            .padding(top = 8.dp, bottom = 8.dp, start = 12.dp, end = 8.dp)
    ) {
        Text(
            text = stringResource(R.string.go_to_profile),
            color = Color.White,
            style = labelsMedium
        )
        Image(
            painter = painterResource(id = R.drawable.ic_right_chevron),
            contentDescription = stringResource(R.string.right_arrow),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Preview
@Composable
private fun GoToProfileButtonPreview() {
    GoToProfileButton({})
}

@Preview
@Composable
private fun HomeScreenFavoritesInfoBannerPreview() {
    HomeScreenFavoritesInfoBanner({})
}