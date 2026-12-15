package com.cornellappdev.score.components.highlights

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cornellappdev.score.model.VideoHighlightData
import com.cornellappdev.score.R
import com.cornellappdev.score.theme.GrayLight
import com.cornellappdev.score.theme.CrimsonPrimary
import com.cornellappdev.score.theme.White

data class HighlightAccountActions(
    val signedIn: Boolean = false,
    val onSignIn: () -> Unit = {},
    val bookmarkedIds: Set<String> = emptySet(),
    val onToggleBookmark: ((VideoHighlightData) -> Unit)? = null,
    val busy: Boolean = false
)

/** Supplied by the app host; defaults allow standalone card previews. */
val LocalHighlightAccountActions = staticCompositionLocalOf { HighlightAccountActions() }

/** Reflects confirmed server state; standalone previews can still use local state. */
@Composable
fun HighlightFavoriteButton(
    highlightKey: String,
    modifier: Modifier = Modifier,
    hasAccount: Boolean = LocalHighlightAccountActions.current.signedIn,
    initiallyFavorited: Boolean = false,
    videoHighlight: VideoHighlightData? = null
) {
    val accountActions = LocalHighlightAccountActions.current
    var previewFavorited by rememberSaveable(highlightKey) { mutableStateOf(initiallyFavorited) }
    val serverBacked = accountActions.onToggleBookmark != null
    val canBookmark = videoHighlight?.id != null
    val unsupported = hasAccount && serverBacked && !canBookmark
    val isFavorited = if (serverBacked) videoHighlight?.id in accountActions.bookmarkedIds
        else previewFavorited
    var showSignIn by rememberSaveable(highlightKey) { mutableStateOf(false) }

    // Keep a 48dp touch target around the design's 32dp button.
    Box(modifier = modifier.size(48.dp), contentAlignment = Alignment.Center) {
        Surface(
            onClick = {
                if (hasAccount) {
                    if (serverBacked) {
                        videoHighlight?.takeIf { canBookmark }?.let { accountActions.onToggleBookmark?.invoke(it) }
                    } else {
                        previewFavorited = !previewFavorited
                    }
                } else {
                    showSignIn = true
                }
            },
            enabled = !accountActions.busy && (!hasAccount || !serverBacked || canBookmark),
            modifier = Modifier.size(32.dp).semantics { selected = isFavorited },
            shape = RoundedCornerShape(8.dp),
            color = if (isFavorited) CrimsonPrimary else White,
            shadowElevation = 3.dp
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_highlight_bookmark),
                contentDescription = when {
                    unsupported -> "Bookmark unavailable for this highlight"
                    isFavorited -> "Unfavorite highlight"
                    else -> "Favorite highlight"
                },
                tint = when {
                    unsupported -> GrayLight
                    isFavorited -> White
                    else -> CrimsonPrimary
                },
                modifier = Modifier.padding(8.dp)
            )
        }
    }

    if (showSignIn) {
        HighlightSignInSheet(
            onDismiss = { showSignIn = false },
            onSignIn = {
                showSignIn = false
                accountActions.onSignIn()
            }
        )
    }
}
