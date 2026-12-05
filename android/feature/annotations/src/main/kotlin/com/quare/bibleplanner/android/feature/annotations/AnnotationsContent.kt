package com.quare.bibleplanner.android.feature.annotations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.quare.bibleplanner.android.designsystem.fold.FoldColumnSplit
import com.quare.bibleplanner.android.designsystem.fold.foldLayoutMinWidth
import com.quare.bibleplanner.android.designsystem.fold.rememberFoldPaneSplit
import com.quare.bibleplanner.android.designsystem.fold.rememberTabletopFold
import com.quare.bibleplanner.android.designsystem.fold.toColumnSplit
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsContentUiModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsUiEvent
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsUiState
import software.quare.loadable.valueOrNull

// Why: the same breakpoint and widths as the shared screen, so both layouts switch at the same window size.
private val wideLayoutMinWidth = 840.dp
private val filterPanelWidth = 220.dp
private val listMaxWidth = 680.dp
private val wideHorizontalPadding = 24.dp
private val wideColumnGap = 32.dp

@Composable
internal fun AnnotationsContent(
    state: AnnotationsUiState,
    onEvent: (AnnotationsUiEvent) -> Unit,
) {
    val loaded = state.content.valueOrNull()
    // Why: a query typed in the wide layout's always-visible field still filters after the window narrows.
    val isSearchShown = state.isSearchOpen || state.searchQuery.isNotEmpty()
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= wideLayoutMinWidth
        val windowWidthPx = constraints.maxWidth
        NavigationBackHandler(
            state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
            isBackEnabled = isSearchShown && !isWide,
            onBackCompleted = { onEvent(AnnotationsUiEvent.OnSearchCloseClick) },
        )
        val tabletopFold = rememberTabletopFold(minWindowWidth = foldLayoutMinWidth)
        val topBar: @Composable (WindowInsets?) -> Unit = { windowInsets ->
            AnnotationsTopBar(
                shownCount = loaded?.shownCount,
                isSearchAvailable = loaded != null && loaded.totalCount > 0,
                isSearchOpen = isSearchShown,
                searchQuery = state.searchQuery,
                isWide = isWide,
                onEvent = onEvent,
                windowInsets = windowInsets ?: TopAppBarDefaults.windowInsets,
            )
        }
        if (tabletopFold != null) {
            AnnotationsTabletopContent(
                fold = tabletopFold,
                reading = {
                    AnnotationsLoadedContent(
                        loaded = loaded,
                        onEvent = onEvent,
                    ) { content ->
                        AnnotationsResultsContent(
                            content = content,
                            state = state,
                            isWide = isWide,
                            onEvent = onEvent,
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = 16.dp,
                            ),
                            modifier = Modifier.widthIn(max = listMaxWidth),
                        )
                    }
                },
                controls = {
                    topBar(WindowInsets())
                    if (loaded != null && loaded.totalCount > 0) {
                        AnnotationsFilterBar(
                            content = loaded,
                            openFilterMenu = state.openFilterMenu,
                            onEvent = onEvent,
                        )
                    }
                },
            )
        } else {
            Scaffold(topBar = { topBar(null) }) { padding ->
                Box(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize(),
                ) {
                    AnnotationsLoadedContent(
                        loaded = loaded,
                        onEvent = onEvent,
                    ) { content ->
                        if (isWide) {
                            WideAnnotationsContent(
                                content = content,
                                state = state,
                                foldSplit = rememberAnnotationsFoldSplit(
                                    windowWidthPx = windowWidthPx,
                                    startInset = padding.calculateStartPadding(LocalLayoutDirection.current),
                                ),
                                onEvent = onEvent,
                            )
                        } else {
                            NarrowAnnotationsContent(
                                content = content,
                                state = state,
                                onEvent = onEvent,
                            )
                        }
                    }
                }
            }
        }
    }
    if (state.isCustomRangePickerOpen && loaded != null) {
        AnnotationsRangePickerDialog(
            customRange = loaded.customRange,
            today = loaded.today,
            onEvent = onEvent,
        )
    }
    state.pendingRemoval?.let { item ->
        AnnotationsRemoveDialog(
            item = item,
            onEvent = onEvent,
        )
    }
}

// Why: the loading and the empty states are the same in every layout; only how the results are laid out differs.
@Composable
private fun AnnotationsLoadedContent(
    loaded: AnnotationsContentUiModel?,
    onEvent: (AnnotationsUiEvent) -> Unit,
    results: @Composable (AnnotationsContentUiModel) -> Unit,
) {
    when {
        loaded == null -> AnnotationsListSkeleton()

        loaded.totalCount == 0 -> AnnotationsEmptyContent(
            otherVersions = loaded.otherVersions,
            onEvent = onEvent,
        )

        else -> results(loaded)
    }
}

@Composable
private fun NarrowAnnotationsContent(
    content: AnnotationsContentUiModel,
    state: AnnotationsUiState,
    onEvent: (AnnotationsUiEvent) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        AnnotationsFilterBar(
            content = content,
            openFilterMenu = state.openFilterMenu,
            onEvent = onEvent,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        AnnotationsResultsContent(
            content = content,
            state = state,
            isWide = false,
            onEvent = onEvent,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 24.dp,
            ),
        )
    }
}

@Composable
private fun WideAnnotationsContent(
    content: AnnotationsContentUiModel,
    state: AnnotationsUiState,
    foldSplit: FoldColumnSplit?,
    onEvent: (AnnotationsUiEvent) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = wideHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(foldSplit?.gap ?: wideColumnGap),
    ) {
        AnnotationsFilterPanel(
            content = content,
            onEvent = onEvent,
            modifier = Modifier
                .width(foldSplit?.startColumnWidth ?: filterPanelWidth)
                .padding(top = 8.dp),
        )
        AnnotationsResultsContent(
            content = content,
            state = state,
            isWide = true,
            onEvent = onEvent,
            contentPadding = PaddingValues(
                top = 8.dp,
                bottom = 32.dp,
            ),
            modifier = Modifier.widthIn(max = listMaxWidth),
        )
    }
}

@Composable
private fun AnnotationsResultsContent(
    content: AnnotationsContentUiModel,
    state: AnnotationsUiState,
    isWide: Boolean,
    onEvent: (AnnotationsUiEvent) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    if (content.shownCount == 0) {
        AnnotationsNoResultsContent(
            query = state.searchQuery.trim(),
            onClearFiltersClick = { onEvent(AnnotationsUiEvent.OnClearFiltersClick) },
            modifier = modifier,
        )
    } else {
        AnnotationsList(
            groups = content.groups,
            otherVersions = content.otherVersions,
            openMenuItemKey = state.openMenuItemKey,
            isWide = isWide,
            onEvent = onEvent,
            contentPadding = contentPadding,
            modifier = modifier.fillMaxSize(),
        )
    }
}

/*
 * Why: on a foldable open like a book the filters take the half before the hinge and the list the half after it,
 * so nothing to read or tap lies across it. A start pane too narrow for the panel keeps the default split, since a
 * wider panel would run across the hinge.
 */
@Composable
private fun rememberAnnotationsFoldSplit(
    windowWidthPx: Int,
    startInset: Dp,
): FoldColumnSplit? = rememberFoldPaneSplit(windowWidthPx = windowWidthPx)?.toColumnSplit(
    startOffset = startInset + wideHorizontalPadding,
    columnSpacing = wideColumnGap,
    startColumnMinWidth = filterPanelWidth,
)
