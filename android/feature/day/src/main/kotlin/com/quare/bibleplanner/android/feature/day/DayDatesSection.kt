package com.quare.bibleplanner.android.feature.day

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.date.rememberDateTimeLabel
import com.quare.bibleplanner.android.designsystem.list.createSegmentedListItemShape
import com.quare.bibleplanner.android.designsystem.list.segmentedListGap
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.feature.day.presentation.model.DatePresentationModel
import com.quare.bibleplanner.feature.day.presentation.model.DayUiState
import kotlinx.datetime.LocalDateTime

internal val dayRowMinHeight = 64.dp

/*
 * Why: the planned date only exists in a plan with a start date and the completed one only on a read day, so the
 * space above the group belongs to its first row and leaves with it.
 */
@Composable
internal fun DayDatesSection(
    state: DayUiState.Loaded,
    transitionScopes: TransitionScopes?,
    topSpacing: Dp,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val day = state.day
    val plannedReadDate = day.plannedReadDate
    val completedRowVisibility = remember { MutableTransitionState(day.isRead) }
    completedRowVisibility.targetState = day.isRead
    // Why: the completed row keeps its place in the group while it animates out, or the corners would jump.
    val isCompletedRowShown = completedRowVisibility.currentState || completedRowVisibility.targetState
    val completedRowIndex = if (plannedReadDate == null) 0 else 1
    Column(modifier = modifier.fillMaxWidth()) {
        plannedReadDate?.let { date ->
            DateRow(
                title = stringResource(R.string.day_planned_read_date),
                shape = createSegmentedListItemShape(
                    index = 0,
                    count = if (isCompletedRowShown) 2 else 1,
                ),
                modifier = Modifier.padding(top = topSpacing),
            ) {
                DayPlannedReadDateText(
                    plannedReadDate = date,
                    weekNumber = state.weekNumber,
                    dayNumber = day.number,
                    transitionScopes = transitionScopes,
                )
            }
        }
        AnimatedVisibility(
            visibleState = completedRowVisibility,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            DateRow(
                title = stringResource(R.string.day_completed_date),
                shape = createSegmentedListItemShape(
                    index = completedRowIndex,
                    count = completedRowIndex + 1,
                ),
                modifier = Modifier.padding(top = if (plannedReadDate == null) topSpacing else segmentedListGap),
                onClick = onEditClick,
                trailing = {
                    OutlinedButton(onClick = onEditClick) {
                        Text(text = stringResource(R.string.day_edit))
                    }
                },
            ) {
                Text(
                    text = state.formattedReadDate?.let { rememberFormattedReadDate(it) }
                        ?: stringResource(R.string.day_no_date_set),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DateRow(
    title: String,
    shape: Shape,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
    value: @Composable () -> Unit,
) {
    DaySurfaceRow(
        shape = shape,
        modifier = modifier,
        onClick = onClick,
    ) {
        // Why: a date read without the title that names it means nothing, so TalkBack reads the two as one item.
        Column(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {},
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            value()
        }
        trailing()
    }
}

@Composable
internal fun DaySurfaceRow(
    shape: Shape,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                // Why: the whole completed row opens the editor, as its card always did; the button only hints at it.
                .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick))
                .heightIn(min = dayRowMinHeight)
                .padding(
                    horizontal = 16.dp,
                    vertical = 8.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
private fun rememberFormattedReadDate(date: DatePresentationModel): String {
    val dateTime = remember(date) {
        LocalDateTime(
            year = date.year,
            month = date.month,
            day = date.day,
            hour = date.hour.toIntOrNull() ?: 0,
            minute = date.minute.toIntOrNull() ?: 0,
        )
    }
    return rememberDateTimeLabel(dateTime)
}
