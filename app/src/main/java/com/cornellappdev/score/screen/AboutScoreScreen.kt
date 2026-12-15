package com.cornellappdev.score.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.cornellappdev.score.R
import com.cornellappdev.score.components.NavigationHeader
import com.cornellappdev.score.theme.CrimsonPrimary
import com.cornellappdev.score.theme.GrayPrimary
import com.cornellappdev.score.theme.Style

@Composable
fun AboutScoreScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().background(Color.White)) {
        NavigationHeader(stringResource(R.string.settings_about), onBack)
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp, 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painterResource(R.drawable.appdev_rocket),
                contentDescription = null,
                modifier = Modifier.size(44.dp, 96.dp),
                tint = CrimsonPrimary
            )
            Text(
                stringResource(R.string.about_score_credit),
                style = Style.labelsNormal, color = GrayPrimary
            )
            Text(
                buildAnnotatedString {
                    append("Cornell")
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("AppDev") }
                },
                style = Style.heading1.copy(fontWeight = FontWeight.Normal),
                color = Color.Black
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 393, heightDp = 758)
@Composable
private fun AboutScoreScreenPreview() {
    AboutScoreScreen(onBack = {})
}
