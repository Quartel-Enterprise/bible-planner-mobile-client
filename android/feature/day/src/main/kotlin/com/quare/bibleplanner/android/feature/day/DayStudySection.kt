package com.quare.bibleplanner.android.feature.day

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.list.segmentedListOuterCorner
import com.quare.bibleplanner.core.books.util.toReadingLabel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyUiAction
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyUiEvent
import com.quare.bibleplanner.feature.daystudy.presentation.viewmodel.DayStudyViewModel
import org.koin.compose.viewmodel.koinViewModel
import software.quare.loadable.Loadable

// Why: the card loads apart from the rest of the day, through the day study's own ViewModel.
@Composable
internal fun DayStudySection(
    passages: List<PassageModel>,
    dayRoute: DayNavRoute,
    onOpenPaywall: () -> Unit,
    onOpenLoginWarning: () -> Unit,
    onShowSnackBar: (String) -> Unit,
    onNavigateToStudy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<DayStudyViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val label = passages.toReadingLabel()
    val resources = LocalContext.current.resources
    LaunchedEffect(passages, dayRoute, label) {
        viewModel.onEvent(
            DayStudyUiEvent.OnStart(
                passages = passages,
                dayRoute = dayRoute,
                label = label,
            ),
        )
    }
    ActionCollector(viewModel.uiAction) { action ->
        when (action) {
            DayStudyUiAction.NavigateToStudy -> onNavigateToStudy()

            DayStudyUiAction.NavigateToPaywall -> onOpenPaywall()

            DayStudyUiAction.NavigateToLoginWarning -> onOpenLoginWarning()

            DayStudyUiAction.ShowOffline -> onShowSnackBar(resources.getString(R.string.day_study_card_offline))

            is DayStudyUiAction.ShowWaitForGenerations -> onShowSnackBar(
                resources.getQuantityString(
                    R.plurals.day_study_card_wait_for_generations,
                    action.count,
                    action.count,
                ),
            )
        }
    }
    when (val card = uiState.card) {
        is Loadable.Loading -> DaySkeletonBox(
            pulse = rememberDaySkeletonPulse(),
            modifier = modifier
                .fillMaxWidth()
                .height(dayStudyCardSkeletonHeight),
            shape = RoundedCornerShape(segmentedListOuterCorner),
        )

        is Loadable.Loaded -> DayStudyCard(
            card = card.value,
            generation = uiState.generation,
            isOpening = uiState.isOpeningStudy,
            onClick = { viewModel.onEvent(DayStudyUiEvent.OnCardClick) },
            modifier = modifier,
        )
    }
}
