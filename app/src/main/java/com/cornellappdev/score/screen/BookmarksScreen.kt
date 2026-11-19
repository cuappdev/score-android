package com.cornellappdev.score.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cornellappdev.score.R
import com.cornellappdev.score.auth.AuthState
import com.cornellappdev.score.auth.AuthStatusOverlay
import com.cornellappdev.score.components.NavigationHeader
import com.cornellappdev.score.model.HighlightData
import com.cornellappdev.score.viewmodel.AccountViewModel

/** Lists the signed-in user's bookmarked highlights. */
@Composable
fun BookmarksScreen(
    viewModel: AccountViewModel,
    onSignIn: () -> Unit,
    onBack: () -> Unit,
) {
    LaunchedEffect(viewModel) { viewModel.refreshAccount() }
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val auth by viewModel.authState.collectAsStateWithLifecycle()
    val status by viewModel.status.collectAsStateWithLifecycle()
    val items = profile.bookmarks

    Column(Modifier.fillMaxSize()) {
        NavigationHeader(stringResource(R.string.profile_bookmarked_highlights), onBack)
        LazyColumn(
            contentPadding = PaddingValues(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (items.isEmpty()) {
                item { Text(stringResource(R.string.profile_no_bookmarks)) }
            }
            items(items) { highlight ->
                Column {
                    ProfileBookmarkCard(highlight)
                    val id = (highlight as? HighlightData.Video)?.data?.id
                    if (id != null) {
                        TextButton(
                            onClick = {
                                if (auth is AuthState.SignedIn) viewModel.toggleBookmark(highlight)
                                else onSignIn()
                            }
                        ) {
                            Text(
                                stringResource(
                                    if (id in profile.bookmarkedHighlightIds)
                                        R.string.account_bookmark_remove
                                    else R.string.account_bookmark_add
                                )
                            )
                        }
                    }
                }
            }
        }
    }
    AuthStatusOverlay(status, viewModel::dismissError)
}
