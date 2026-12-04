package com.quare.bibleplanner.android.feature.readingplan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.quare.bibleplanner.android.designsystem.layout.LocalRevealHostedTabBar
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.feature.readingplan.presentation.content.ReadingPlanListItem
import com.quare.bibleplanner.feature.readingplan.presentation.content.buildReadingPlanWeekItems
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiEvent
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiState
import com.valentinilk.shimmer.ShimmerBounds
import com.valentinilk.shimmer.rememberShimmer
import kotlinx.coroutines.delay

/*
 * Why: baseline profile journeys (tools/baseline-profile) find the list by its tag. The window's width decides the
 * columns, not the room the rail leaves: from 600 to 839 (a tablet or an unfolded foldable held upright) the plan
 * stays in one readable column beside the rail, and two columns start at the expanded width class. A phone on its
 * side is narrower than that on many devices but too short for one column, so a compact height splits it too, as
 * long as the rail leaves room for two columns.
 */
private const val PLANS_LIST_TAG = "plans_list"
private const val SIDE_PANEL_ITEM_COUNT = 2
private const val SCROLL_LAYOUT_SETTLE_MILLIS = 100L
private const val SCROLL_TO_TOP_SETTLE_MILLIS = 400L
private val twoColumnContentMaxWidth = 1000.dp
private val singleColumnContentMaxWidth = 560.dp
private val headerHeight = 64.dp
private val weeksColumnTopSpacing = 8.dp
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
    ReadingPlanScrollEffect(
        state = state,
        lazyListState = lazyListState,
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
            contentPadding = contentPadding,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun ReadingPlanScrollEffect(
    state: ReadingPlanUiState,
    lazyListState: LazyListState,
    onEvent: (ReadingPlanUiEvent) -> Unit,
) {
    val currentOnEvent by rememberUpdatedState(onEvent)
    val activeWeekNumber = (state as? ReadingPlanUiState.Loaded)?.planStatus?.nextDay?.weekNumber
    LaunchedEffect(lazyListState, activeWeekNumber) {
        snapshotFlow { lazyListState.firstVisibleItemIndex to lazyListState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                currentOnEvent(ReadingPlanUiEvent.OnScrollStateChange(isScrolledDown = index > 0 || offset > 0))
                val visibleKeys = lazyListState.layoutInfo.visibleItemsInfo.map { it.key }
                val isActiveRowVisible = HERO_ITEM_KEY in visibleKeys ||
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
    includeSidePanel: Boolean,
    lazyListState: LazyListState,
    onEvent: (ReadingPlanUiEvent) -> Unit,
) {
    val currentOnEvent by rememberUpdatedState(onEvent)
    val currentLoadedState by rememberUpdatedState(state as? ReadingPlanUiState.Loaded)
    val scrollToWeekNumber = state.scrollToWeekNumber
    val isLoaded = state is ReadingPlanUiState.Loaded
    /*
     * Why: keyed on the request, not the whole state. The scroll flips isScrolledDown and isActiveRowVisible, and
     * restarting on those new states would pause and replay the scroll halfway through.
     */
    val revealHostedTabBar = LocalRevealHostedTabBar.current
    LaunchedEffect(scrollToWeekNumber, isLoaded) {
        if (scrollToWeekNumber <= 0 || !isLoaded) return@LaunchedEffect
        val skipAutomaticScroll = state.scrollToWeekIsAutomatic && includeSidePanel
        if (!skipAutomaticScroll) {
            delay(SCROLL_LAYOUT_SETTLE_MILLIS)
            val targetIndex = currentLoadedState?.let { loadedState ->
                getWeekItemIndex(
                    state = loadedState,
                    leadingItemCount = if (includeSidePanel) SIDE_PANEL_ITEM_COUNT else 0,
                    weekNumber = scrollToWeekNumber,
                )
            } ?: -1
            if (targetIndex >= 0) {
                revealHostedTabBar()
                lazyListState.animateScrollToItem(index = targetIndex)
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
    contentPadding: PaddingValues,
    onEvent: (ReadingPlanUiEvent) -> Unit,
) {
    val loadedState = state as? ReadingPlanUiState.Loaded
    val shimmer = if (loadedState == null) rememberShimmer(shimmerBounds = ShimmerBounds.Window) else null
    val windowInfo = LocalWindowInfo.current
    val windowSize = with(LocalDensity.current) { windowInfo.containerSize.toSize().toDpSize() }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isSplit = windowSize.width >= twoColumnWindowWidth ||
            (maxWidth >= landscapePhoneMinContentWidth && windowSize.height < compactWindowHeight)
        val contentWidth = maxWidth.coerceAtMost(
            if (isSplit) twoColumnContentMaxWidth else singleColumnContentMaxWidth,
        )
        ScrollToWeekEffect(
            state = state,
            includeSidePanel = !isSplit,
            lazyListState = lazyListState,
            onEvent = onEvent,
        )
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
                onEvent = onEvent,
            )
        }
        val weeks: LazyListScope.(Dp) -> Unit = { itemWidth ->
            weekItems(
                loadedState = loadedState,
                shimmer = shimmer,
                itemWidth = itemWidth,
                transitionScopes = transitionScopes,
                onEvent = onEvent,
            )
        }
        if (isSplit) {
            ReadingPlanSplitList(
                maxWidth = maxWidth,
                contentWidth = contentWidth,
                contentPadding = contentPadding,
                lazyListState = lazyListState,
                header = header,
                leftContent = sidePanel,
                rightContent = weeks,
            )
        } else {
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

// Why: the order selector and the menu stay in reach while the list scrolls under them.
@Composable
private fun ReadingPlanSingleList(
    contentWidth: Dp,
    contentPadding: PaddingValues,
    lazyListState: LazyListState,
    header: @Composable (Modifier) -> Unit,
    content: LazyListScope.() -> Unit,
) {
    val layoutDirection = LocalLayoutDirection.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val startPadding = contentPadding.calculateStartPadding(layoutDirection)
        val endPadding = contentPadding.calculateEndPadding(layoutDirection)
        header(
            Modifier
                .padding(
                    start = startPadding,
                    end = endPadding,
                ).widthIn(max = contentWidth)
                .fillMaxWidth(),
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag(PLANS_LIST_TAG),
            state = lazyListState,
            contentPadding = PaddingValues(
                start = startPadding,
                end = endPadding,
                bottom = contentPadding.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(readingPlanItemSpacing),
            content = content,
        )
    }
}

/*
 * Why: both columns are full-width lists, so a vertical swipe in the empty margins around the centered content
 * still scrolls, as in the shared ResponsiveSplitColumn.
 */
@Composable
private fun ReadingPlanSplitList(
    maxWidth: Dp,
    contentWidth: Dp,
    contentPadding: PaddingValues,
    lazyListState: LazyListState,
    header: @Composable (Modifier) -> Unit,
    leftContent: LazyListScope.(Dp) -> Unit,
    rightContent: LazyListScope.(Dp) -> Unit,
) {
    val layoutDirection = LocalLayoutDirection.current
    val startInset = contentPadding.calculateStartPadding(layoutDirection)
    val endInset = contentPadding.calculateEndPadding(layoutDirection)
    val availableWidth = (maxWidth - startInset - endInset).coerceAtLeast(0.dp)
    val columnsWidth = contentWidth.coerceAtMost(availableWidth)
    val sideMargin = (availableWidth - columnsWidth) / 2
    val halfSpacing = readingPlanItemSpacing / 2
    val columnWidth = (columnsWidth - readingPlanItemSpacing).coerceAtLeast(0.dp) / 2
    val startPadding = startInset + sideMargin
    val topPadding = contentPadding.calculateTopPadding()
    Row(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .width(startPadding + columnWidth + halfSpacing)
                .fillMaxHeight()
                .padding(top = topPadding),
        ) {
            header(
                Modifier
                    .padding(start = startPadding)
                    .width(columnWidth),
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                state = rememberLazyListState(),
                contentPadding = PaddingValues(
                    start = startPadding,
                    end = halfSpacing,
                    bottom = contentPadding.calculateBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(readingPlanItemSpacing),
            ) {
                leftContent(columnWidth)
            }
        }
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag(PLANS_LIST_TAG),
            state = lazyListState,
            contentPadding = PaddingValues(
                start = halfSpacing,
                top = topPadding + weeksColumnTopSpacing,
                end = endInset + sideMargin,
                bottom = contentPadding.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(readingPlanItemSpacing),
        ) {
            rightContent(columnWidth)
        }
    }
}

/*
 * Why: the shared getReadingPlanWeekScrollIndex counts the order selector as a list item, and here it is pinned above
 * the list.
 */
private fun getWeekItemIndex(
    state: ReadingPlanUiState.Loaded,
    leadingItemCount: Int,
    weekNumber: Int,
): Int {
    val indexInWeeks = buildReadingPlanWeekItems(state).indexOfFirst { item ->
        item is ReadingPlanListItem.Week && item.week.weekPlan.number == weekNumber
    }
    return if (indexInWeeks >= 0) leadingItemCount + indexInWeeks else -1
}
