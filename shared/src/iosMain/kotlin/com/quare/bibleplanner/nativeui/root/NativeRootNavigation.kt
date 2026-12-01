package com.quare.bibleplanner.nativeui.root

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.navigation.toRootLayout
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.core.model.route.PendingBibleUpdatesNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackDestination
import com.quare.bibleplanner.feature.bibleversion.domain.usecase.ShouldShowBibleUpdatePromptUseCase
import com.quare.bibleplanner.feature.daystudy.domain.model.DayStudyPanelRatio
import com.quare.bibleplanner.feature.daystudy.presentation.viewmodel.DayStudyPanelViewModel
import com.quare.bibleplanner.nativeui.NativeScreenFactory
import com.quare.bibleplanner.navigation.hostBackStack
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

/*
 * Why: the SwiftUI root's host of the shared back stack, the iOS analogue of RootAppNavDisplay and of the web's
 * NavigationPresenter: it has AppBackStack follow the Navigator's commands, tracks each destination, reports the
 * root's width so the study companion opens beside the day or the reader, and lays the entries out as the scene
 * strategies do. It also opens the pending Bible updates prompt when there are new revisions to offer, as the
 * Compose root's PendingBibleUpdatesPromptOverlay does. Only one host per process follows the commands, so Swift keeps
 * exactly one of these, and only while the Compose root isn't drawing; dispose() stops it.
 */
class NativeRootNavigation(
    screenFactory: NativeScreenFactory,
) {
    private val koin = KoinPlatform.getKoin()
    private val backStack = koin.get<AppBackStack>()
    private val navigator = koin.get<Navigator>()
    private val trackDestination = koin.get<TrackDestination>()
    private val screens = NativeRootScreens(screenFactory)
    private val scope = MainScope()
    private val panelHolder = ViewModelHolder(DayStudyPanelViewModel::class) { koin.get() }
    private val isWide = MutableStateFlow(false)
    private var entries: List<NativeRootEntry> = emptyList()

    val stateWatcher: FlowWatcher<NativeRootState> = FlowWatcher(
        flow = combine(
            flow = backStack.entries,
            flow2 = isWide,
            transform = ::toState,
        ),
        scope = scope,
    )

    // Why: the share of the width the day or the reader keeps beside its study, which the user drags and the app keeps.
    val readingFractionWatcher: FlowWatcher<Float> = FlowWatcher(
        flow = panelHolder.viewModel.readingFraction,
        scope = scope,
    )

    val minReadingFraction: Float = DayStudyPanelRatio.MIN

    val maxReadingFraction: Float = DayStudyPanelRatio.MAX

    init {
        scope.hostBackStack(
            backStack = backStack,
            navigator = navigator,
            trackDestination = trackDestination,
            // Why: as RootAppNavDisplay does on each new top, so a day or reader opened wide gets its study.
            onNewTop = {
                backStack.updateLayout(
                    isWide = isWide.value,
                    isCollapsingCompanion = false,
                )
            },
        )
        promptPendingBibleUpdates()
    }

    // Why: once per root, as the Compose root's overlay asks once per composition of the root.
    private fun promptPendingBibleUpdates() {
        val shouldShowBibleUpdatePrompt = koin.get<ShouldShowBibleUpdatePromptUseCase>()
        scope.launch {
            if (shouldShowBibleUpdatePrompt()) navigator.navigate(PendingBibleUpdatesNavRoute)
        }
    }

    // Why: the width rule is RootAppNavDisplay's (wider than 700 points); a narrowed window drops the companion study.
    fun onWideLayoutChange(isWide: Boolean) {
        val wasWide = this.isWide.value
        if (isWide == wasWide) return
        backStack.updateLayout(
            isWide = isWide,
            isCollapsingCompanion = wasWide && backStack.hasStudyCompanionOnTop,
        )
        this.isWide.value = isWide
    }

    // Why: the back swipe moves the stack directly, as NavDisplay's onBack does; the study beside a day leaves with it.
    fun navigateBack() {
        backStack.navigateBack()
    }

    fun onReadingFractionCommit(fraction: Float) {
        panelHolder.viewModel.onReadingFractionChanged(fraction)
    }

    // Why: the tabs aren't on the shared back stack, so a tab switch is tracked as the Compose main screen does.
    fun onTabSelected(tab: MainNavRouteDestination) {
        trackDestination(tab)
    }

    fun dispose() {
        scope.cancel()
        panelHolder.clear()
    }

    private fun toState(
        routes: List<NavKey>,
        isWide: Boolean,
    ): NativeRootState {
        entries = routes.toEntries(entries)
        val layout = entries.toRootLayout(
            isWide = isWide,
            routeOf = NativeRootEntry::route,
            isOverlay = screens::isOverlay,
            hidesOverlaysBelow = screens::isHidingOverlaysBelow,
        )
        return NativeRootState(
            pages = layout.pages,
            overlays = layout.overlays,
            isWide = isWide,
        )
    }

    // Why: an entry keeps its identity while its route stays, even when a route below it is swapped for another.
    private fun List<NavKey>.toEntries(previous: List<NativeRootEntry>): List<NativeRootEntry> {
        val unused = previous.toMutableList()
        return map { route ->
            val index = unused.indexOfFirst { entry -> entry.route == route }
            if (index >= 0) {
                unused.removeAt(index)
            } else {
                NativeRootEntry(
                    route = route,
                    screens = screens,
                    navigator = navigator,
                )
            }
        }
    }
}
