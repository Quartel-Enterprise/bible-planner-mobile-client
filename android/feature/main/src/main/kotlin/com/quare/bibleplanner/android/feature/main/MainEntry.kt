package com.quare.bibleplanner.android.feature.main

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.NavigationForwardHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.layout.LocalSidePanelItemId
import com.quare.bibleplanner.android.navigation.LocalMainEntryAnimatedContentScope
import com.quare.bibleplanner.android.navigation.getBookListPane
import com.quare.bibleplanner.android.navigation.transition.rememberNavigationTransitions
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.core.navigation.RequiredNativeEntryProvider
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackDestination
import com.quare.bibleplanner.feature.main.presentation.model.MainScreenUiAction
import com.quare.bibleplanner.feature.main.presentation.navhost.NavTabState
import com.quare.bibleplanner.feature.main.presentation.navhost.rememberNavTabState
import com.quare.bibleplanner.feature.main.presentation.viewmodel.MainScreenViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

internal fun MainNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    // Why: a book only opens from the Books tab, so the main screen is the list a book's panel sits beside.
    metadata = getBookListPane(),
) {
    MainEntryContent(animatedContentScope = LocalNavAnimatedContentScope.current)
}

@Composable
private fun MainEntryContent(animatedContentScope: AnimatedContentScope) {
    val viewModel = koinViewModel<MainScreenViewModel>()
    val tabState = rememberNavTabState()
    val trackDestination = koinInject<TrackDestination>()
    val selectedTab = tabState.selectedTab
    LaunchedEffect(selectedTab) {
        trackDestination(selectedTab)
    }
    ActionCollector(viewModel.uiAction) { uiAction ->
        when (uiAction) {
            is MainScreenUiAction.NavigateToBottomRoute ->
                (uiAction.route as? MainNavRouteDestination)?.let(tabState::switchTo)
        }
    }
    NavigationForwardHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isForwardEnabled = tabState.canGoForward,
        onForwardCompleted = tabState::goForward,
    )
    val navigator = koinInject<Navigator>()
    val openBookId = LocalSidePanelItemId.current
    /*
     * Why: a book open in the panel beside the list belongs to the Books tab, and the rail stays in reach beside it,
     * so leaving the tab closes the book instead of carrying it along to another tab.
     */
    LaunchedEffect(
        selectedTab,
        openBookId,
    ) {
        if (openBookId != null && selectedTab != MainNavRouteDestination.Books) {
            navigator.navigateBackFrom(BookDetailsNavRoute(bookId = openBookId))
        }
    }
    val tabItems by viewModel.mainNavigationItemModels.collectAsState()
    MainContent(
        tabItems = tabItems,
        selectedTab = selectedTab,
        onEvent = viewModel::onEvent,
    ) {
        MainTabsNavDisplay(
            tabState = tabState,
            animatedContentScope = animatedContentScope,
        )
        // Why: declared after the tabs' own back handling, so back closes the book before it walks the tab history.
        NavigationBackHandler(
            state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
            isBackEnabled = openBookId != null,
            onBackCompleted = {
                openBookId?.let { bookId -> navigator.navigateBackFrom(BookDetailsNavRoute(bookId = bookId)) }
            },
        )
    }
}

@Composable
private fun MainTabsNavDisplay(
    tabState: NavTabState,
    animatedContentScope: AnimatedContentScope,
) {
    // Why: the app's provider covers the tab keys too, so a tab without a native screen fails instead of falling back.
    val nativeEntries = koinInject<RequiredNativeEntryProvider>()
    val navigationTransitions = rememberNavigationTransitions()
    // Why: native tabs only get their key, so they read the root entry's scope here for their shared elements.
    CompositionLocalProvider(LocalMainEntryAnimatedContentScope provides animatedContentScope) {
        NavDisplay(
            entries = tabState.toDecoratedEntries(nativeEntries::entryFor),
            modifier = Modifier.fillMaxSize(),
            onBack = tabState::goBack,
            transitionSpec = { navigationTransitions.createTabSwitchTransition() },
            popTransitionSpec = { navigationTransitions.createTabSwitchTransition() },
            predictivePopTransitionSpec = { navigationTransitions.createTabSwitchTransition() },
        )
    }
}
