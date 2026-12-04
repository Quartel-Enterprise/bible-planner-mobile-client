package com.quare.bibleplanner.android.feature.readingplan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.feature.readingplan.presentation.content.buildReadingPlanWeekItems
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiEvent
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiState
import com.quare.bibleplanner.feature.readingplan.presentation.model.WeekGroup
import com.valentinilk.shimmer.Shimmer

private const val HERO_ACTIONS_ITEM_KEY = "hero_actions"
private const val HERO_ACTIONS_ITEM_COUNT = 1
private val tabletopTopSpacing = 16.dp

/*
 * Why: on a foldable standing like a laptop the upright half is for reading (today's passage and the progress) and
 * the half lying flat is for touching (the order selector, the hero's buttons and the weeks), with nothing across the
 * hinge.
 */
@Composable
internal fun ReadingPlanTabletopLayout(
    state: ReadingPlanUiState,
    shimmer: Shimmer?,
    transitionScopes: TransitionScopes?,
    maxWidth: Dp,
    foldTop: Dp,
    foldBottom: Dp,
    contentPadding: PaddingValues,
    currentWeekListState: LazyListState,
    lazyListState: LazyListState,
    header: @Composable (Modifier) -> Unit,
    onEvent: (ReadingPlanUiEvent) -> Unit,
) {
    val loadedState = state as? ReadingPlanUiState.Loaded
    val layoutDirection = LocalLayoutDirection.current
    val startPadding = contentPadding.calculateStartPadding(layoutDirection)
    val endPadding = contentPadding.calculateEndPadding(layoutDirection)
    val paneWidth = (maxWidth - startPadding - endPadding).coerceAtLeast(0.dp) / 2
    val listPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding())
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = startPadding,
                end = endPadding,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(foldTop)
                .verticalScroll(rememberScrollState())
                .padding(
                    top = contentPadding.calculateTopPadding() + tabletopTopSpacing,
                    bottom = tabletopTopSpacing,
                ),
        ) {
            val sectionModifier = Modifier
                .weight(1f)
                .padding(horizontal = horizontalItemPadding)
            if (loadedState != null) {
                ReadingPlanHeroCard(
                    modifier = sectionModifier,
                    planStatus = loadedState.planStatus,
                    showsActions = false,
                    onEvent = onEvent,
                )
                ReadingPlanProgressCard(
                    modifier = sectionModifier,
                    state = loadedState,
                )
            } else if (shimmer != null) {
                ReadingPlanHeroSkeleton(
                    modifier = sectionModifier,
                    shimmer = shimmer,
                )
                ReadingPlanProgressSkeleton(
                    modifier = sectionModifier,
                    shimmer = shimmer,
                )
            }
        }
        Spacer(modifier = Modifier.height(foldBottom - foldTop))
        header(Modifier.fillMaxWidth())
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                state = currentWeekListState,
                contentPadding = listPadding,
                verticalArrangement = Arrangement.spacedBy(readingPlanItemSpacing),
            ) {
                if (loadedState != null) {
                    centeredItem(
                        key = HERO_ACTIONS_ITEM_KEY,
                        itemWidth = paneWidth,
                    ) {
                        ReadingPlanHeroActionsRow(
                            modifier = Modifier.padding(horizontal = horizontalItemPadding),
                            planStatus = loadedState.planStatus,
                            onEvent = onEvent,
                        )
                    }
                }
                weekItems(
                    loadedState = loadedState,
                    shimmer = shimmer,
                    itemWidth = paneWidth,
                    transitionScopes = transitionScopes,
                    includesGroup = { group -> group == WeekGroup.Current },
                    onEvent = onEvent,
                )
            }
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag(PLANS_LIST_TAG),
                state = lazyListState,
                contentPadding = listPadding,
                verticalArrangement = Arrangement.spacedBy(readingPlanItemSpacing),
            ) {
                weekItems(
                    loadedState = loadedState,
                    shimmer = shimmer,
                    itemWidth = paneWidth,
                    transitionScopes = transitionScopes,
                    includesGroup = { group -> group != WeekGroup.Current },
                    onEvent = onEvent,
                )
            }
        }
    }
}

/*
 * Why: the current week has a list of its own here, below the hero's buttons, so a week is looked up in the list
 * that holds it instead of through the shared index, which counts one list.
 */
internal suspend fun scrollTabletopToWeek(
    state: ReadingPlanUiState.Loaded,
    weekNumber: Int,
    currentWeekListState: LazyListState,
    lazyListState: LazyListState,
) {
    val (currentItems, otherItems) = buildReadingPlanWeekItems(state)
        .partition { item -> item.toGroup() == WeekGroup.Current }
    val currentIndex = getWeekItemIndex(
        items = currentItems,
        weekNumber = weekNumber,
    )
    val otherIndex = getWeekItemIndex(
        items = otherItems,
        weekNumber = weekNumber,
    )
    if (currentIndex >= 0) {
        // Why: the week that leads the list keeps the hero's buttons above it in view.
        currentWeekListState.animateScrollToItem(
            index = if (currentIndex == 0) 0 else currentIndex + HERO_ACTIONS_ITEM_COUNT,
        )
    } else if (otherIndex >= 0) {
        lazyListState.animateScrollToItem(index = otherIndex)
    }
}
