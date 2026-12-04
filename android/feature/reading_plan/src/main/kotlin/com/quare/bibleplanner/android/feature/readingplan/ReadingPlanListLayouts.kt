package com.quare.bibleplanner.android.feature.readingplan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.feature.readingplan.presentation.content.ReadingPlanListItem

/*
 * Why: baseline profile journeys (tools/baseline-profile) find the list by its tag, so it sits on the list that
 * holds the weeks.
 */
internal const val PLANS_LIST_TAG = "plans_list"
private val weeksColumnTopSpacing = 8.dp

// Why: the order selector and the menu stay in reach while the list scrolls under them.
@Composable
internal fun ReadingPlanSingleList(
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
internal fun ReadingPlanSplitList(
    panes: ReadingPlanSplitPanes,
    contentPadding: PaddingValues,
    lazyListState: LazyListState,
    header: @Composable (Modifier) -> Unit,
    leftContent: LazyListScope.(Dp) -> Unit,
    rightContent: LazyListScope.(Dp) -> Unit,
) {
    val topPadding = contentPadding.calculateTopPadding()
    val bottomPadding = contentPadding.calculateBottomPadding()
    Row(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .width(panes.leftPaneWidth)
                .fillMaxHeight()
                .padding(top = topPadding),
        ) {
            header(
                Modifier
                    .padding(start = panes.leftStartPadding)
                    .width(panes.leftItemWidth),
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                state = rememberLazyListState(),
                contentPadding = PaddingValues(
                    start = panes.leftStartPadding,
                    end = panes.leftEndPadding,
                    bottom = bottomPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(readingPlanItemSpacing),
            ) {
                leftContent(panes.leftItemWidth)
            }
        }
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag(PLANS_LIST_TAG),
            state = lazyListState,
            contentPadding = PaddingValues(
                start = panes.rightStartPadding,
                top = topPadding + weeksColumnTopSpacing,
                end = panes.rightEndPadding,
                bottom = bottomPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(readingPlanItemSpacing),
        ) {
            rightContent(panes.rightItemWidth)
        }
    }
}

internal fun createCenteredSplitPanes(
    maxWidth: Dp,
    contentMaxWidth: Dp,
    startPadding: Dp,
    endPadding: Dp,
): ReadingPlanSplitPanes {
    val availableWidth = (maxWidth - startPadding - endPadding).coerceAtLeast(0.dp)
    val contentWidth = contentMaxWidth.coerceAtMost(availableWidth)
    val sideMargin = (availableWidth - contentWidth) / 2
    val halfSpacing = readingPlanItemSpacing / 2
    val columnWidth = (contentWidth - readingPlanItemSpacing).coerceAtLeast(0.dp) / 2
    return ReadingPlanSplitPanes(
        leftPaneWidth = startPadding + sideMargin + columnWidth + halfSpacing,
        leftItemWidth = columnWidth,
        rightItemWidth = columnWidth,
        leftStartPadding = startPadding + sideMargin,
        leftEndPadding = halfSpacing,
        rightStartPadding = halfSpacing,
        rightEndPadding = endPadding + sideMargin,
    )
}

// Why: on a foldable opened like a book each column fills its own half, so nothing is drawn across the hinge.
internal fun createFoldSplitPanes(
    maxWidth: Dp,
    foldStart: Dp,
    foldEnd: Dp,
    startPadding: Dp,
    endPadding: Dp,
): ReadingPlanSplitPanes = ReadingPlanSplitPanes(
    leftPaneWidth = foldStart,
    leftItemWidth = (foldStart - startPadding).coerceAtLeast(0.dp),
    rightItemWidth = (maxWidth - foldEnd - endPadding).coerceAtLeast(0.dp),
    leftStartPadding = startPadding,
    leftEndPadding = 0.dp,
    rightStartPadding = foldEnd - foldStart,
    rightEndPadding = endPadding,
)

/*
 * Why: the shared getReadingPlanWeekScrollIndex counts the order selector as a list item, and here it is pinned above
 * the list. A week that opens its section is reached through the section's title, so the title isn't left above the
 * top of the list.
 */
internal fun getWeekItemIndex(
    items: List<ReadingPlanListItem>,
    weekNumber: Int,
): Int {
    val weekIndex = items.indexOfFirst { item ->
        item is ReadingPlanListItem.Week && item.week.weekPlan.number == weekNumber
    }
    return if (items.getOrNull(weekIndex - 1) is ReadingPlanListItem.SectionHeader) weekIndex - 1 else weekIndex
}
