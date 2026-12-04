package com.quare.bibleplanner.android.feature.readingplan

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.toSize
import com.quare.bibleplanner.android.designsystem.fold.WindowFold
import com.quare.bibleplanner.android.designsystem.fold.WindowFoldOrientation
import com.quare.bibleplanner.android.designsystem.fold.rememberWindowFold
import com.quare.bibleplanner.android.designsystem.layout.LocalRevealHostedTabBar
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.feature.readingplan.presentation.content.buildReadingPlanWeekItems
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiEvent
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiState
import com.valentinilk.shimmer.ShimmerBounds
import com.valentinilk.shimmer.rememberShimmer
import kotlinx.coroutines.delay

/*
 * Why: the window's width decides the columns, not the room the rail leaves: from 600 to 839 (a tablet or an
 * unfolded foldable held upright) the plan stays in one readable column beside the rail, and two columns start at
 * the expanded width class. A phone on its side is narrower than that on many devices but too short for one column,
 * so a compact height splits it too, as long as the rail leaves room for two columns.
 */
private const val SIDE_PANEL_ITEM_COUNT = 2
private const val SCROLL_LAYOUT_SETTLE_MILLIS = 100L
private const val SCROLL_TO_TOP_SETTLE_MILLIS = 400L
private val twoColumnContentMaxWidth = 1000.dp
private val singleColumnContentMaxWidth = 560.dp
private val headerHeight = 64.dp
private val twoColumnWindowWidth = 840.dp
private val landscapePhoneMinContentWidth = 600.dp
private val compactWindowHeight = 480.dp

@Composable
internal fun ReadingPlanContent(
    state: ReadingPlanUiState,
    transitionScopes: TransitionScopes?,
    onEvent: (ReadingPlanUiEvent) -> Unit,
) {
    val lazyListState = rememberLazyListState()
    val fold = rememberWindowFold()
    val isTabletop = fold?.isTabletop() == true
    ReadingPlanScrollEffect(
        state = state,
        lazyListState = lazyListState,
        isHeroPinned = isTabletop,
        onEvent = onEvent,
    )
    ReadingPlanTabScaffold(
        floatingActionButton = {
            ReadingPlanFabsColumn(
                state = state,
                onEvent = onEvent,
            )
        },
    ) { contentPadding ->
        ReadingPlanList(
            state = state,
            transitionScopes = transitionScopes,
            lazyListState = lazyListState,
            fold = fold,
            contentPadding = contentPadding,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun ReadingPlanScrollEffect(
    state: ReadingPlanUiState,
    lazyListState: LazyListState,
    isHeroPinned: Boolean,
    onEvent: (ReadingPlanUiEvent) -> Unit,
) {
    val currentOnEvent by rememberUpdatedState(onEvent)
    val activeWeekNumber = (state as? ReadingPlanUiState.Loaded)?.planStatus?.nextDay?.weekNumber
    LaunchedEffect(
        lazyListState,
        activeWeekNumber,
        isHeroPinned,
    ) {
        snapshotFlow { lazyListState.firstVisibleItemIndex to lazyListState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                currentOnEvent(ReadingPlanUiEvent.OnScrollStateChange(isScrolledDown = index > 0 || offset > 0))
                val visibleKeys = lazyListState.layoutInfo.visibleItemsInfo.map { it.key }
                val isActiveRowVisible = isHeroPinned ||
                    HERO_ITEM_KEY in visibleKeys ||
                    (activeWeekNumber != null && activeWeekNumber in visibleKeys)
                currentOnEvent(ReadingPlanUiEvent.OnActiveRowVisibilityChange(isActiveRowVisible))
            }
    }
    val revealHostedTabBar = LocalRevealHostedTabBar.current
    LaunchedEffect(state.scrollToTop) {
        if (state.scrollToTop) {
            revealHostedTabBar()
            lazyListState.animateScrollToItem(index = 0)
            delay(SCROLL_TO_TOP_SETTLE_MILLIS)
            currentOnEvent(ReadingPlanUiEvent.OnScrollToTopCompleted)
        }
    }
}

@Composable
private fun ScrollToWeekEffect(
    state: ReadingPlanUiState,
    skipsAutomaticScroll: Boolean,
    onEvent: (ReadingPlanUiEvent) -> Unit,
    scrollToWeek: suspend (ReadingPlanUiState.Loaded, Int) -> Unit,
) {
    val currentOnEvent by rememberUpdatedState(onEvent)
    val currentLoadedState by rememberUpdatedState(state as? ReadingPlanUiState.Loaded)
    val currentScrollToWeek by rememberUpdatedState(scrollToWeek)
    val scrollToWeekNumber = state.scrollToWeekNumber
    val isLoaded = state is ReadingPlanUiState.Loaded
    /*
     * Why: keyed on the request, not the whole state. The scroll flips isScrolledDown and isActiveRowVisible, and
     * restarting on those new states would pause and replay the scroll halfway through.
     */
    LaunchedEffect(scrollToWeekNumber, isLoaded) {
        if (scrollToWeekNumber <= 0 || !isLoaded) return@LaunchedEffect
        if (!(state.scrollToWeekIsAutomatic && skipsAutomaticScroll)) {
            delay(SCROLL_LAYOUT_SETTLE_MILLIS)
            currentLoadedState?.let { loadedState ->
                currentScrollToWeek(loadedState, scrollToWeekNumber)
            }
        }
        currentOnEvent(ReadingPlanUiEvent.OnScrollToWeekCompleted)
    }
}

@Composable
private fun ReadingPlanList(
    state: ReadingPlanUiState,
    transitionScopes: TransitionScopes?,
    lazyListState: LazyListState,
    fold: WindowFold?,
    contentPadding: PaddingValues,
    onEvent: (ReadingPlanUiEvent) -> Unit,
) {
    val loadedState = state as? ReadingPlanUiState.Loaded
    val shimmer = if (loadedState == null) rememberShimmer(shimmerBounds = ShimmerBounds.Window) else null
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val windowInfo = LocalWindowInfo.current
    val windowSize = with(density) { windowInfo.containerSize.toSize().toDpSize() }
    val bookFold = fold?.takeIf { it.orientation == WindowFoldOrientation.VERTICAL }
    val isTabletop = fold?.isTabletop() == true
    val currentWeekListState = rememberLazyListState()
    val revealHostedTabBar = LocalRevealHostedTabBar.current
    var originInWindow by remember { mutableStateOf(IntOffset.Zero) }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates -> originInWindow = coordinates.positionInWindow().round() },
    ) {
        val isSplit = bookFold != null ||
            windowSize.width >= twoColumnWindowWidth ||
            (maxWidth >= landscapePhoneMinContentWidth && windowSize.height < compactWindowHeight)
        ScrollToWeekEffect(
            state = state,
            skipsAutomaticScroll = !isSplit && !isTabletop,
            onEvent = onEvent,
        ) { targetState, weekNumber ->
            if (isTabletop) {
                scrollTabletopToWeek(
                    state = targetState,
                    weekNumber = weekNumber,
                    currentWeekListState = currentWeekListState,
                    lazyListState = lazyListState,
                )
            } else {
                val targetIndex = getWeekItemIndex(
                    items = buildReadingPlanWeekItems(targetState),
                    weekNumber = weekNumber,
                )
                if (targetIndex >= 0) {
                    revealHostedTabBar()
                    lazyListState.animateScrollToItem(
                        index = targetIndex + if (isSplit) 0 else SIDE_PANEL_ITEM_COUNT,
                    )
                }
            }
        }
        val header: @Composable (Modifier) -> Unit = { modifier ->
            ReadingPlanHeaderRow(
                modifier = modifier
                    .heightIn(min = headerHeight)
                    .padding(
                        start = horizontalItemPadding,
                        end = 4.dp,
                    ),
                selectedReadingPlan = state.selectedReadingPlan,
                isShowingMenu = state.isShowingMenu,
                isShowingOrderMenu = state.isShowingOrderMenu,
                onEvent = onEvent,
            )
        }
        val sidePanel: LazyListScope.(Dp) -> Unit = { itemWidth ->
            sidePanelItems(
                state = state,
                shimmer = shimmer,
                itemWidth = itemWidth,
                showsHeroActions = true,
                onEvent = onEvent,
            )
        }
        val weeks: LazyListScope.(Dp) -> Unit = { itemWidth ->
            weekItems(
                loadedState = loadedState,
                shimmer = shimmer,
                itemWidth = itemWidth,
                transitionScopes = transitionScopes,
                includesGroup = { true },
                onEvent = onEvent,
            )
        }
        when {
            fold != null && isTabletop -> ReadingPlanTabletopLayout(
                state = state,
                shimmer = shimmer,
                transitionScopes = transitionScopes,
                maxWidth = maxWidth,
                foldTop = with(density) { (fold.bounds.top - originInWindow.y).coerceAtLeast(0).toDp() },
                foldBottom = with(density) { (fold.bounds.bottom - originInWindow.y).coerceAtLeast(0).toDp() },
                contentPadding = contentPadding,
                currentWeekListState = currentWeekListState,
                lazyListState = lazyListState,
                header = header,
                onEvent = onEvent,
            )

            isSplit -> {
                val startPadding = contentPadding.calculateStartPadding(layoutDirection)
                val endPadding = contentPadding.calculateEndPadding(layoutDirection)
                ReadingPlanSplitList(
                    panes = if (bookFold != null) {
                        createFoldSplitPanes(
                            maxWidth = maxWidth,
                            foldStart = with(
                                density,
                            ) { (bookFold.bounds.left - originInWindow.x).coerceAtLeast(0).toDp() },
                            foldEnd = with(
                                density,
                            ) { (bookFold.bounds.right - originInWindow.x).coerceAtLeast(0).toDp() },
                            startPadding = startPadding,
                            endPadding = endPadding,
                        )
                    } else {
                        createCenteredSplitPanes(
                            maxWidth = maxWidth,
                            contentMaxWidth = twoColumnContentMaxWidth,
                            startPadding = startPadding,
                            endPadding = endPadding,
                        )
                    },
                    contentPadding = contentPadding,
                    lazyListState = lazyListState,
                    header = header,
                    leftContent = sidePanel,
                    rightContent = weeks,
                )
            }

            else -> {
                val contentWidth = maxWidth.coerceAtMost(singleColumnContentMaxWidth)
                ReadingPlanSingleList(
                    contentWidth = contentWidth,
                    contentPadding = contentPadding,
                    lazyListState = lazyListState,
                    header = header,
                ) {
                    sidePanel(contentWidth)
                    weeks(contentWidth)
                }
            }
        }
    }
}

private fun WindowFold.isTabletop(): Boolean = orientation == WindowFoldOrientation.HORIZONTAL && isHalfOpened
