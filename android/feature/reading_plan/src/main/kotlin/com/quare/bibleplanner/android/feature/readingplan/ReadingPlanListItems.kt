package com.quare.bibleplanner.android.feature.readingplan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMode
import com.quare.bibleplanner.feature.readingplan.presentation.content.COLLAPSED_WEEK_LIMIT
import com.quare.bibleplanner.feature.readingplan.presentation.content.ReadingPlanListItem
import com.quare.bibleplanner.feature.readingplan.presentation.content.buildReadingPlanWeekItems
import com.quare.bibleplanner.feature.readingplan.presentation.content.getReadingPlanItemKey
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiEvent
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiState
import com.quare.bibleplanner.feature.readingplan.presentation.model.WeekGroup
import com.valentinilk.shimmer.Shimmer

internal const val HERO_ITEM_KEY = "hero"
private const val WEEK_SKELETON_COUNT = 4
internal val readingPlanItemSpacing = 8.dp
internal val horizontalItemPadding = 16.dp

internal fun LazyListScope.sidePanelItems(
    state: ReadingPlanUiState,
    shimmer: Shimmer?,
    itemWidth: Dp,
    showsHeroActions: Boolean,
    onEvent: (ReadingPlanUiEvent) -> Unit,
) {
    val loadedState = state as? ReadingPlanUiState.Loaded
    val sectionModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = horizontalItemPadding)
    centeredItem(
        key = HERO_ITEM_KEY,
        itemWidth = itemWidth,
    ) {
        if (loadedState != null) {
            ReadingPlanHeroCard(
                modifier = sectionModifier,
                planStatus = loadedState.planStatus,
                showsActions = showsHeroActions,
                onEvent = onEvent,
            )
        } else if (shimmer != null) {
            ReadingPlanHeroSkeleton(
                modifier = sectionModifier,
                shimmer = shimmer,
            )
        }
    }
    centeredItem(
        key = "progress",
        itemWidth = itemWidth,
    ) {
        if (loadedState != null) {
            ReadingPlanProgressCard(
                modifier = sectionModifier.padding(top = 4.dp),
                state = loadedState,
            )
        } else if (shimmer != null) {
            ReadingPlanProgressSkeleton(
                modifier = sectionModifier.padding(top = 4.dp),
                shimmer = shimmer,
            )
        }
    }
}

internal fun LazyListScope.weekItems(
    loadedState: ReadingPlanUiState.Loaded?,
    shimmer: Shimmer?,
    itemWidth: Dp,
    transitionScopes: TransitionScopes?,
    includesGroup: ((WeekGroup) -> Boolean)?,
    onEvent: (ReadingPlanUiEvent) -> Unit,
) {
    if (loadedState == null) {
        if (shimmer != null && includesGroup?.invoke(WeekGroup.Current) != false) {
            weekSkeletonItems(
                shimmer = shimmer,
                itemWidth = itemWidth,
            )
        }
        return
    }
    items(
        items = buildReadingPlanWeekItems(loadedState).let { weekItems ->
            if (includesGroup == null) weekItems else weekItems.filter { item -> includesGroup(item.toGroup()) }
        },
        key = ::getReadingPlanItemKey,
    ) { item ->
        CenteredItemBox(
            modifier = Modifier.animateItem(),
            itemWidth = itemWidth,
        ) {
            when (item) {
                is ReadingPlanListItem.SectionHeader -> ReadingPlanSectionHeaderText(
                    group = item.group,
                    isBehind = loadedState.planStatus.mode == PlanMode.Behind,
                )

                is ReadingPlanListItem.Week -> ReadingPlanWeekCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalItemPadding),
                    week = item.week,
                    flashTargetGlobalIndex = loadedState.flashTargetGlobalIndex,
                    transitionScopes = transitionScopes,
                    onEvent = onEvent,
                )

                is ReadingPlanListItem.ShowMore -> ReadingPlanShowMoreButton(
                    group = item.group,
                    totalWeeks = item.totalWeeks,
                    isExpanded = item.group.isExpanded(loadedState),
                    onEvent = onEvent,
                )
            }
        }
    }
}

private fun LazyListScope.weekSkeletonItems(
    shimmer: Shimmer,
    itemWidth: Dp,
) {
    centeredItem(
        key = "week_shimmer_section_header",
        itemWidth = itemWidth,
    ) {
        ReadingPlanSectionHeaderSkeleton(shimmer = shimmer)
    }
    repeat(WEEK_SKELETON_COUNT) { index ->
        centeredItem(
            key = "week_shimmer_$index",
            itemWidth = itemWidth,
        ) {
            ReadingPlanWeekSkeleton(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalItemPadding),
                shimmer = shimmer,
                isCurrent = index == 0,
            )
        }
    }
}

internal fun LazyListScope.centeredItem(
    key: Any,
    itemWidth: Dp,
    content: @Composable () -> Unit,
) {
    item(key = key) {
        CenteredItemBox(
            itemWidth = itemWidth,
            content = content,
        )
    }
}

@Composable
private fun CenteredItemBox(
    itemWidth: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Box(modifier = Modifier.width(itemWidth)) {
            content()
        }
    }
}

@Composable
private fun ReadingPlanSectionHeaderText(
    group: WeekGroup,
    isBehind: Boolean,
) {
    Text(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 24.dp,
                end = 24.dp,
                top = 12.dp,
            ),
        text = stringResource(group.toSectionRes(isBehind = isBehind)),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        color = if (group == WeekGroup.Current) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    )
}

@Composable
private fun ReadingPlanShowMoreButton(
    group: WeekGroup,
    totalWeeks: Int,
    isExpanded: Boolean,
    onEvent: (ReadingPlanUiEvent) -> Unit,
) {
    val hiddenCount = (totalWeeks - COLLAPSED_WEEK_LIMIT).coerceAtLeast(0)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
    ) {
        TextButton(onClick = { onEvent(group.toToggleEvent()) }) {
            Text(
                text = if (isExpanded) {
                    stringResource(R.string.reading_plan_see_less)
                } else {
                    pluralStringResource(R.plurals.reading_plan_see_more_weeks, hiddenCount, hiddenCount)
                },
            )
            Icon(
                modifier = Modifier.padding(start = 6.dp),
                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
            )
        }
    }
}

internal fun ReadingPlanListItem.toGroup(): WeekGroup = when (this) {
    is ReadingPlanListItem.SectionHeader -> group
    is ReadingPlanListItem.Week -> week.group
    is ReadingPlanListItem.ShowMore -> group
}

private fun WeekGroup.toSectionRes(isBehind: Boolean): Int = when (this) {
    WeekGroup.Current -> if (isBehind) {
        R.string.reading_plan_section_current_behind
    } else {
        R.string.reading_plan_section_current
    }

    WeekGroup.Upcoming -> R.string.reading_plan_section_upcoming

    WeekGroup.Completed -> R.string.reading_plan_section_completed
}

private fun WeekGroup.isExpanded(state: ReadingPlanUiState.Loaded): Boolean = when (this) {
    WeekGroup.Upcoming -> state.upcomingExpanded
    WeekGroup.Completed -> state.completedExpanded
    WeekGroup.Current -> true
}

private fun WeekGroup.toToggleEvent(): ReadingPlanUiEvent = if (this == WeekGroup.Completed) {
    ReadingPlanUiEvent.OnToggleCompletedExpanded
} else {
    ReadingPlanUiEvent.OnToggleUpcomingExpanded
}
