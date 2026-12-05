package com.quare.bibleplanner.android.feature.day

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.LocalWindowFold
import com.quare.bibleplanner.android.designsystem.insets.asStable
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.feature.day.presentation.model.DayPassageRow
import com.quare.bibleplanner.feature.day.presentation.model.DayUiEvent
import com.quare.bibleplanner.feature.day.presentation.model.DayUiState

// Why: rows stretched past this width are hard to scan, so the column stays centered on tablets held upright.
internal val narrowContentMaxWidth = 560.dp
internal val wideReadingMaxWidth = 560.dp
private val askAiFabClearance = 88.dp
private val tabletopMinWindowWidth = 600.dp
internal val daySectionGap = 16.dp
private val dayWideSectionGap = 20.dp
private val dayNotesGap = 4.dp // Why: the delete button beside the notes title already adds space above it.
private const val DAY_CONTENT_TAG = "day_content" // Why: the baseline profile journeys find the day by this tag.

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DayContent(
    state: DayUiState,
    isWide: Boolean,
    snackbarHostState: SnackbarHostState,
    transitionScopes: TransitionScopes?,
    onEvent: (DayUiEvent) -> Unit,
    studySection: @Composable (DayUiState.Loaded) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width
            .toDp()
    }
    // Why: a flip phone folds too, but is too narrow for two columns in each half.
    val tabletopFold = LocalWindowFold.current?.takeIf { fold ->
        fold.isTabletop && windowWidth >= tabletopMinWindowWidth
    }
    val isNarrow = !isWide && tabletopFold == null
    // Why: the tabletop layout draws its own header only once loaded, so its skeleton keeps the bar's back button.
    val hasTopBar = isNarrow || (tabletopFold != null && state is DayUiState.Loading)
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .then(if (isNarrow) Modifier.nestedScroll(scrollBehavior.nestedScrollConnection) else Modifier),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (isNarrow && state is DayUiState.Loaded) {
                DayAskAiFab(onClick = { onEvent(DayUiEvent.OnAskAiClick) })
            }
        },
        topBar = {
            if (hasTopBar) {
                DayTopBar(
                    state = state,
                    transitionScopes = transitionScopes,
                    scrollBehavior = scrollBehavior,
                    onEvent = onEvent,
                )
            }
        },
        // Why: CMP-10789 crashes on unattached insets when Nav3 moves a screen between scenes.
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.asStable(),
    ) { paddingValues ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .consumeWindowInsets(paddingValues)
            .imePadding()
        when (state) {
            // Why: tabletop has no study panel beside the day, so its skeleton holds no place for one.
            DayUiState.Loading -> DayLoadingSkeleton(
                isWide = isWide,
                onBackClick = { onEvent(DayUiEvent.OnBackClick) },
                modifier = contentModifier,
            )

            is DayUiState.Loaded -> if (isWide) {
                DayWideContent(
                    state = state,
                    transitionScopes = transitionScopes,
                    onEvent = onEvent,
                    modifier = contentModifier,
                )
            } else if (tabletopFold != null) {
                // Why: the day fills the window, so the fold's window pixels only lack the insets the content skips.
                val density = LocalDensity.current
                val topPadding = paddingValues.calculateTopPadding()
                DayTabletopContent(
                    state = state,
                    transitionScopes = transitionScopes,
                    upperHalfHeight = with(density) { tabletopFold.bounds.top.toDp() } - topPadding,
                    foldHeight = with(density) { tabletopFold.bounds.height.toDp() },
                    onEvent = onEvent,
                    studySection = studySection,
                    modifier = contentModifier,
                )
            } else {
                DayNarrowContent(
                    state = state,
                    transitionScopes = transitionScopes,
                    onEvent = onEvent,
                    studySection = studySection,
                    modifier = contentModifier,
                )
            }
        }
    }
    (state as? DayUiState.Loaded)?.datePickerUiState?.let { datePickerUiState ->
        datePickerUiState.visiblePicker?.let { picker ->
            DayReadDatePicker(
                picker = picker,
                datePickerUiState = datePickerUiState,
                onEvent = onEvent,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayTopBar(
    state: DayUiState,
    transitionScopes: TransitionScopes?,
    scrollBehavior: TopAppBarScrollBehavior,
    onEvent: (DayUiEvent) -> Unit,
) {
    TopAppBar(
        title = {
            when (state) {
                is DayUiState.Loaded -> DayHeaderTitle(
                    state = state,
                    transitionScopes = transitionScopes,
                )

                DayUiState.Loading -> DayHeaderTitleSkeleton(pulse = rememberDaySkeletonPulse())
            }
        },
        navigationIcon = {
            DayBackButton(onClick = { onEvent(DayUiEvent.OnBackClick) })
        },
        scrollBehavior = scrollBehavior,
        windowInsets = TopAppBarDefaults.windowInsets.asStable(),
    )
}

@Composable
internal fun DayBackButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.day_back),
        )
    }
}

@Composable
private fun DayNarrowContent(
    state: DayUiState.Loaded,
    transitionScopes: TransitionScopes?,
    onEvent: (DayUiEvent) -> Unit,
    studySection: @Composable (DayUiState.Loaded) -> Unit,
    modifier: Modifier = Modifier,
) {
    val day = state.day
    LazyColumn(
        modifier = modifier.testTag(DAY_CONTENT_TAG),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 4.dp,
            bottom = askAiFabClearance,
        ),
    ) {
        centeredItem(key = "study") {
            studySection(state)
        }
        centeredItem(key = "read_status") {
            DayReadStatusButton(
                isDayRead = day.isRead,
                onClick = { onEvent(DayUiEvent.OnDayReadToggle) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = daySectionGap),
            )
        }
        centeredItem(key = "passages") {
            DayPassagesSection(
                rows = rememberPassageRows(state),
                onEvent = onEvent,
                modifier = Modifier.padding(top = daySectionGap),
            )
        }
        centeredItem(key = "dates") {
            DayDatesSection(
                state = state,
                transitionScopes = transitionScopes,
                topSpacing = daySectionGap,
                onEditClick = { onEvent(DayUiEvent.OnEditDateClick) },
            )
        }
        centeredItem(key = "notes") {
            DayNotesSection(
                notes = day.notes.orEmpty(),
                onEvent = onEvent,
                modifier = Modifier.padding(top = dayNotesGap),
            )
        }
    }
}

/*
 * Why: passageRows builds a new list on every read, and a new list keeps the card from skipping the recompositions
 * each notes keystroke causes; the rows only change with the passages and their read status.
 */
@Composable
internal fun rememberPassageRows(state: DayUiState.Loaded): List<DayPassageRow> =
    remember(state.day.passages, state.chapterReadStatus) { state.passageRows }

private fun LazyListScope.centeredItem(
    key: String,
    content: @Composable () -> Unit,
) {
    item(key = key) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = narrowContentMaxWidth)
                    .fillMaxWidth(),
            ) {
                content()
            }
        }
    }
}

// Why: on wide screens the day study opens in the panel beside this one, so this column leaves it out.
@Composable
private fun DayWideContent(
    state: DayUiState.Loaded,
    transitionScopes: TransitionScopes?,
    onEvent: (DayUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val day = state.day
    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = wideReadingMaxWidth)
                .fillMaxWidth()
                .fillMaxHeight(),
        ) {
            DayWideHeader(
                onBackClick = { onEvent(DayUiEvent.OnBackClick) },
            ) {
                DayHeaderTitle(
                    state = state,
                    transitionScopes = transitionScopes,
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 16.dp,
                    ),
            ) {
                DayPassagesSection(
                    rows = rememberPassageRows(state),
                    onEvent = onEvent,
                )
                DayReadStatusButton(
                    isDayRead = day.isRead,
                    onClick = { onEvent(DayUiEvent.OnDayReadToggle) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = dayWideSectionGap),
                )
                DayAskAiButton(
                    onClick = { onEvent(DayUiEvent.OnAskAiClick) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = daySectionSpacing),
                )
                DayDatesSection(
                    state = state,
                    transitionScopes = transitionScopes,
                    topSpacing = dayWideSectionGap,
                    onEditClick = { onEvent(DayUiEvent.OnEditDateClick) },
                )
                DayNotesSection(
                    notes = day.notes.orEmpty(),
                    onEvent = onEvent,
                    modifier = Modifier.padding(top = dayNotesGap),
                )
            }
        }
    }
}
