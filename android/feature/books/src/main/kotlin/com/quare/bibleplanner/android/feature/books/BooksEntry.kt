package com.quare.bibleplanner.android.feature.books

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.layout.LocalHostedTabBarHeight
import com.quare.bibleplanner.android.designsystem.layout.LocalRevealHostedTabBar
import com.quare.bibleplanner.android.designsystem.layout.LocalSidePanelItemId
import com.quare.bibleplanner.android.designsystem.layout.ReserveHostedTabBarHeightEffect
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.designsystem.transition.LocalSharedTransitionScope
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.android.navigation.LocalMainEntryAnimatedContentScope
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiAction
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent
import com.quare.bibleplanner.feature.books.presentation.utils.rememberBooksLazyGridStates
import com.quare.bibleplanner.feature.books.presentation.viewmodel.BooksViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

internal fun MainNavRouteDestination.Books.toNavEntry(): NavEntry<NavKey> = NavEntry(key = this) {
    BooksTabEntryContent()
}

@Composable
private fun BooksTabEntryContent() {
    val viewModel = koinViewModel<BooksViewModel>()
    val state by viewModel.uiState.collectAsState()
    val lazyGridStates = rememberBooksLazyGridStates()
    val isScrolled by remember(state) {
        derivedStateOf {
            val activeState = lazyGridStates.getCurrent(state)
            activeState.firstVisibleItemIndex > 0 || activeState.firstVisibleItemScrollOffset > 0
        }
    }
    val revealHostedTabBar = LocalRevealHostedTabBar.current
    ActionCollector(viewModel.uiAction) { action ->
        when (action) {
            BooksUiAction.ScrollToTop -> {
                revealHostedTabBar()
                lazyGridStates.scrollAllToTop()
            }
        }
    }
    ReserveHostedTabBarHeightEffect()
    val openBookId = LocalSidePanelItemId.current
    val navigator = koinInject<Navigator>()
    // Why: beside its own book the list and the book would both draw the shared elements of one transition.
    val transitionScopes = if (openBookId == null) rememberBooksTransitionScopes() else null
    ExpressiveTheme {
        BooksContent(
            state = state,
            isScrolled = isScrolled,
            lazyGridState = lazyGridStates.getCurrent(state),
            transitionScopes = transitionScopes,
            hostedTabBarHeight = LocalHostedTabBarHeight.current ?: 0.dp,
            onEvent = { event ->
                val clickedBookId = (event as? BooksUiEvent.OnBookClick)?.book?.id?.name
                /*
                 * Why: the open book leaves the back stack before the next one enters, through the same ordered
                 * commands, so back closes the panel instead of walking through the books opened before.
                 */
                if (openBookId != null && clickedBookId != null && clickedBookId != openBookId) {
                    navigator.navigateBackFrom(BookDetailsNavRoute(bookId = openBookId))
                }
                viewModel.onEvent(event)
            },
        )
    }
}

@Composable
private fun rememberBooksTransitionScopes(): TransitionScopes? {
    val sharedTransitionScope = LocalSharedTransitionScope.current ?: return null
    val animatedVisibilityScope = LocalMainEntryAnimatedContentScope.current ?: return null
    // Why: a new instance on every state change would keep every book item from skipping recomposition.
    return remember(sharedTransitionScope, animatedVisibilityScope) {
        TransitionScopes(
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
        )
    }
}
