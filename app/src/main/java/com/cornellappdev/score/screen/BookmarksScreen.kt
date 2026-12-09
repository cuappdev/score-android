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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cornellappdev.score.R
import com.cornellappdev.score.auth.AuthState
import com.cornellappdev.score.auth.AuthStatusOverlay
import com.cornellappdev.score.components.NavigationHeader
import com.cornellappdev.score.model.HighlightData
import com.cornellappdev.score.util.sampleArticleHighlightData
import com.cornellappdev.score.util.sampleVideoHighlightData
import com.cornellappdev.score.viewmodel.AccountViewModel

/** Lists the signed-in user's bookmarked highlights. */
@Composable
fun BookmarksScreen(
    onSignIn: () -> Unit,
    onBack: () -> Unit,
    viewModel: AccountViewModel = hiltViewModel(),
) {
    LaunchedEffect(viewModel) { viewModel.refreshAccount() }
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val auth by viewModel.authState.collectAsStateWithLifecycle()
    val status by viewModel.status.collectAsStateWithLifecycle()

    BookmarksScreenLayout(
        bookmarks = profile.bookmarks,
        bookmarkedIds = profile.bookmarkedHighlightIds,
        onToggleBookmark = { highlight ->
            if (auth is AuthState.SignedIn) viewModel.toggleBookmark(highlight) else onSignIn()
        },
        onBack = onBack,
    )
    AuthStatusOverlay(status, viewModel::dismissError)
}

/** Bookmarks layout without a view model, also used by previews. */
@Composable
private fun BookmarksScreenLayout(
    bookmarks: List<HighlightData>,
    bookmarkedIds: Set<String>,
    onToggleBookmark: (HighlightData) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        NavigationHeader(stringResource(R.string.profile_bookmarked_highlights), onBack)
        LazyColumn(
            contentPadding = PaddingValues(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (bookmarks.isEmpty()) {
                item { Text(stringResource(R.string.profile_no_bookmarks)) }
            }
            items(bookmarks) { highlight ->
                Column {
                    ProfileBookmarkCard(highlight)
                    val id = (highlight as? HighlightData.Video)?.data?.id
                    if (id != null) {
                        TextButton(onClick = { onToggleBookmark(highlight) }) {
                            Text(
                                stringResource(
                                    if (id in bookmarkedIds) R.string.account_bookmark_remove
                                    else R.string.account_bookmark_add
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 393, heightDp = 758)
@Composable
private fun BookmarksScreenPreview() {
    BookmarksScreenLayout(
        bookmarks = listOf(
            HighlightData.Video(sampleVideoHighlightData.copy(id = "bookmarked")),
            HighlightData.Article(sampleArticleHighlightData),
        ),
        bookmarkedIds = setOf("bookmarked"),
        onToggleBookmark = {},
        onBack = {},
    )
}

@Preview(showBackground = true, widthDp = 393, heightDp = 758)
@Composable
private fun BookmarksScreenEmptyPreview() {
    BookmarksScreenLayout(
        bookmarks = emptyList(),
        bookmarkedIds = emptySet(),
        onToggleBookmark = {},
        onBack = {},
    )
}
