package com.quare.bibleplanner.android.feature.readingplan

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.createSegmentedListItemShape
import com.quare.bibleplanner.android.designsystem.list.segmentedListGap
import com.quare.bibleplanner.android.designsystem.list.segmentedListInnerCorner
import com.quare.bibleplanner.android.designsystem.list.segmentedListOuterCorner
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.android.designsystem.transition.sharedElementOf
import com.quare.bibleplanner.core.utils.SharedTransitionAnimationUtils
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiEvent
import com.quare.bibleplanner.feature.readingplan.presentation.model.WeekGroup
import com.quare.bibleplanner.feature.readingplan.presentation.model.WeekPlanPresentationModel

private const val PROGRESS_ANIMATION_MILLIS = 400
private const val EXPANDED_ARROW_ROTATION = 180f
private const val COLLAPSED_ARROW_ROTATION = 0f
private val weekHeaderMinHeight = 64.dp

@Composable
internal fun ReadingPlanWeekCard(
    week: WeekPlanPresentationModel,
    flashTargetGlobalIndex: Int,
    transitionScopes: TransitionScopes?,
    onEvent: (ReadingPlanUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dayPlans = week.dayPlans
    val rowCount = dayPlans.size + 1
    Column(modifier = modifier.fillMaxWidth()) {
        // Why: the header's lower corners follow the days sliding in or out, instead of jumping ahead of them.
        val headerBottomCorner by animateDpAsState(
            targetValue = if (week.isExpanded) segmentedListInnerCorner else segmentedListOuterCorner,
            label = "weekHeaderBottomCorner",
        )
        WeekHeaderRow(
            week = week,
            shape = RoundedCornerShape(
                topStart = segmentedListOuterCorner,
                topEnd = segmentedListOuterCorner,
                bottomEnd = headerBottomCorner,
                bottomStart = headerBottomCorner,
            ),
            transitionScopes = transitionScopes,
            onEvent = onEvent,
        )
        AnimatedVisibility(
            visible = week.isExpanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(
                modifier = Modifier.padding(top = segmentedListGap),
                verticalArrangement = Arrangement.spacedBy(segmentedListGap),
            ) {
                dayPlans.forEachIndexed { index, dayPlan ->
                    ReadingPlanDayItem(
                        weekNumber = week.weekPlan.number,
                        dayPlan = dayPlan,
                        shape = createSegmentedListItemShape(
                            index = index + 1,
                            count = rowCount,
                        ),
                        isFlashing = flashTargetGlobalIndex != 0 && dayPlan.globalDayIndex == flashTargetGlobalIndex,
                        transitionScopes = transitionScopes,
                        onEvent = onEvent,
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekHeaderRow(
    week: WeekPlanPresentationModel,
    shape: Shape,
    transitionScopes: TransitionScopes?,
    onEvent: (ReadingPlanUiEvent) -> Unit,
) {
    val weekNumber = week.weekPlan.number
    val totalDays = week.totalDays
    val isCurrent = week.group == WeekGroup.Current
    val animatedProgress by animateFloatAsState(
        targetValue = if (totalDays > 0) week.readDaysCount.toFloat() / totalDays.toFloat() else 0f,
        animationSpec = tween(
            durationMillis = PROGRESS_ANIMATION_MILLIS,
            easing = LinearEasing,
        ),
        label = "weekProgressAnimation",
    )
    val animatedReadDays by animateIntAsState(
        targetValue = week.readDaysCount,
        label = "weekReadDaysAnimation",
    )
    val summary = stringResource(R.string.reading_plan_week_progress_summary, animatedReadDays, totalDays)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = weekHeaderMinHeight)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable { onEvent(ReadingPlanUiEvent.OnWeekExpandClick(weekNumber)) }
            .padding(
                horizontal = 16.dp,
                vertical = 8.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (week.group == WeekGroup.Completed) {
            CompletedWeekBadge()
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                modifier = Modifier.sharedElementOf(
                    transitionScopes = transitionScopes,
                    key = SharedTransitionAnimationUtils.buildWeekNumberId(weekNumber),
                ),
                text = stringResource(R.string.reading_plan_week_number, weekNumber),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (isCurrent) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .height(4.dp)
                        .clip(CircleShape),
                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                    strokeCap = StrokeCap.Round,
                    gapSize = (-15).dp,
                    drawStopIndicator = {},
                )
            }
        }
        ExpandArrowIcon(isExpanded = week.isExpanded)
    }
}

@Composable
private fun ExpandArrowIcon(isExpanded: Boolean) {
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) EXPANDED_ARROW_ROTATION else COLLAPSED_ARROW_ROTATION,
        label = "weekArrowRotation",
    )
    Icon(
        modifier = Modifier
            .size(24.dp)
            .rotate(rotation),
        imageVector = Icons.Default.KeyboardArrowDown,
        contentDescription = stringResource(
            if (isExpanded) R.string.reading_plan_collapse else R.string.reading_plan_expand,
        ),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun CompletedWeekBadge() {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            modifier = Modifier.size(18.dp),
            imageVector = Icons.Default.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
        )
    }
}
