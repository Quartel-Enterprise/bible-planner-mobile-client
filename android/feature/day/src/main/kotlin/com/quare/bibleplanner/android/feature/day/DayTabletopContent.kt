package com.quare.bibleplanner.android.feature.day

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.feature.day.presentation.model.DayUiEvent
import com.quare.bibleplanner.feature.day.presentation.model.DayUiState

private val tabletopHorizontalPadding = 24.dp
private val tabletopColumnGap = 24.dp

/*
 * Why: standing like a laptop, the upper half is the one the reader looks at and the lower one lies under the
 * hands, so what is read (passages, study and dates) goes above the hinge and what is touched (mark as read, ask
 * the AI and the notes) below it. Each half scrolls on its own, since neither can borrow the other's height.
 */
@Composable
internal fun DayTabletopContent(
    state: DayUiState.Loaded,
    transitionScopes: TransitionScopes?,
    upperHalfHeight: Dp,
    foldHeight: Dp,
    onEvent: (DayUiEvent) -> Unit,
    studySection: @Composable (DayUiState.Loaded) -> Unit,
    modifier: Modifier = Modifier,
) {
    val day = state.day
    // Why: the cards beside the passages start level with the first row, below the title, at any font scale.
    val passagesTitleHeight = with(LocalDensity.current) {
        MaterialTheme.typography.titleSmall.lineHeight
            .toDp()
    } + daySectionSpacing
    Column(modifier = modifier) {
        Column(modifier = Modifier.height(upperHalfHeight.coerceAtLeast(0.dp))) {
            DayWideHeader(onBackClick = { onEvent(DayUiEvent.OnBackClick) }) {
                DayHeaderTitle(
                    state = state,
                    transitionScopes = transitionScopes,
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = tabletopHorizontalPadding,
                        end = tabletopHorizontalPadding,
                        top = 8.dp,
                        bottom = 16.dp,
                    ),
                horizontalArrangement = Arrangement.spacedBy(tabletopColumnGap),
            ) {
                DayPassagesSection(
                    rows = rememberPassageRows(state),
                    onEvent = onEvent,
                    modifier = Modifier.weight(1f),
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = passagesTitleHeight),
                ) {
                    studySection(state)
                    DayDatesSection(
                        state = state,
                        transitionScopes = transitionScopes,
                        topSpacing = daySectionGap,
                        onEditClick = { onEvent(DayUiEvent.OnEditDateClick) },
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(foldHeight))
        Row(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = tabletopHorizontalPadding,
                    vertical = 16.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(tabletopColumnGap),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(daySectionSpacing),
            ) {
                DayReadStatusButton(
                    isDayRead = day.isRead,
                    onClick = { onEvent(DayUiEvent.OnDayReadToggle) },
                    modifier = Modifier.fillMaxWidth(),
                )
                DayAskAiButton(
                    onClick = { onEvent(DayUiEvent.OnAskAiClick) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            DayNotesSection(
                notes = day.notes.orEmpty(),
                onEvent = onEvent,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
