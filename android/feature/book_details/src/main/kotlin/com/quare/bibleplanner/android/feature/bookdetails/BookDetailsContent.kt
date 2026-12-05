package com.quare.bibleplanner.android.feature.bookdetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.dialog.AppAlertDialog
import com.quare.bibleplanner.android.designsystem.fold.rememberWindowFold
import com.quare.bibleplanner.android.designsystem.transition.SharedTransitionModifierFactory
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.android.designsystem.transition.sharedElementOf
import com.quare.bibleplanner.core.books.presentation.model.titleRes
import com.quare.bibleplanner.core.books.util.toBookNameResource
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiEvent
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState
import com.quare.bibleplanner.feature.bookdetails.presentation.utils.toSynopsisResource
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource as sharedStringResource

// Why: the same breakpoint and width cap as the shared screen's ResponsiveColumn.
internal val twoColumnsMinWidth = 600.dp
internal val contentMaxWidth = 800.dp
private val sidePanelContentMaxWidth = 560.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BookDetailsContent(
    state: BookDetailsUiState,
    isInSidePanel: Boolean,
    transitionScopes: TransitionScopes?,
    onEvent: (BookDetailsUiEvent) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    // Why: in a side panel the screen takes the panel's surface instead of painting the window's over it.
    val containerColor = if (isInSidePanel) {
        MaterialTheme.colorScheme.surfaceContainerLowest
    } else {
        MaterialTheme.colorScheme.background
    }
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = containerColor,
        topBar = {
            BookDetailsTopBar(
                state = state,
                isInSidePanel = isInSidePanel,
                containerColor = containerColor,
                transitionScopes = transitionScopes,
                scrollBehavior = scrollBehavior,
                onEvent = onEvent,
            )
        },
    ) { innerPadding ->
        when (state) {
            BookDetailsUiState.Loading -> BookDetailsSkeleton(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
            )

            is BookDetailsUiState.Success -> BookDetailsLoadedContent(
                state = state,
                isInSidePanel = isInSidePanel,
                transitionScopes = transitionScopes,
                onEvent = onEvent,
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookDetailsTopBar(
    state: BookDetailsUiState,
    isInSidePanel: Boolean,
    containerColor: Color,
    transitionScopes: TransitionScopes?,
    scrollBehavior: TopAppBarScrollBehavior,
    onEvent: (BookDetailsUiEvent) -> Unit,
) {
    CenterAlignedTopAppBar(
        title = {
            if (state is BookDetailsUiState.Success) {
                val bookName = sharedStringResource(state.id.toBookNameResource())
                Text(
                    text = bookName,
                    modifier = if (transitionScopes == null) {
                        Modifier
                    } else {
                        SharedTransitionModifierFactory.getTopBarBookNameSharedTransitionModifier(
                            sharedTransitionScope = transitionScopes.sharedTransitionScope,
                            animatedVisibilityScope = transitionScopes.animatedVisibilityScope,
                            bookName = bookName,
                        )
                    },
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = { onEvent(BookDetailsUiEvent.OnBackClick) }) {
                // Why: a panel beside the list is closed, not gone back from: the list never left.
                Icon(
                    imageVector = if (isInSidePanel) Icons.Default.Close else Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = androidStringResource(
                        if (isInSidePanel) R.string.book_details_close else R.string.book_details_back,
                    ),
                )
            }
        },
        actions = {
            if (state is BookDetailsUiState.Success) {
                IconToggleButton(
                    checked = state.isFavorite,
                    onCheckedChange = { onEvent(BookDetailsUiEvent.OnToggleFavorite) },
                ) {
                    Icon(
                        imageVector = if (state.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = androidStringResource(R.string.book_details_favorite),
                        tint = if (state.isFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.sharedElementOf(
                            transitionScopes = transitionScopes,
                            key = "favorite-${state.id.name}",
                        ),
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = containerColor,
            scrolledContainerColor = containerColor,
        ),
        scrollBehavior = scrollBehavior,
    )
}

@Composable
private fun BookDetailsLoadedContent(
    state: BookDetailsUiState.Success,
    isInSidePanel: Boolean,
    transitionScopes: TransitionScopes?,
    onEvent: (BookDetailsUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bookName = sharedStringResource(state.id.toBookNameResource())
    val synopsis = sharedStringResource(state.id.toSynopsisResource())
    val bookGroupName = sharedStringResource(state.bookGroup.titleRes)
    var isConfirmingUnmarkAll by rememberSaveable { mutableStateOf(false) }
    val progressCard: @Composable () -> Unit = {
        BookDetailsProgressCard(
            progress = state.progress,
            readChaptersCount = state.readChaptersCount,
            totalChaptersCount = state.totalChaptersCount,
            readPercentage = state.readPercentage,
            bookIdName = state.id.name,
            transitionScopes = transitionScopes,
        )
    }
    val synopsisSection: @Composable () -> Unit = {
        BookDetailsSynopsisSection(
            synopsis = synopsis,
            bookGroupName = bookGroupName,
            bookGroupSharedKey = "book-group-${state.bookGroup}",
            isExpanded = state.isSynopsisExpanded,
            transitionScopes = transitionScopes,
            onToggleExpanded = { onEvent(BookDetailsUiEvent.OnToggleSynopsisExpanded) },
        )
    }
    val chaptersGrid: @Composable () -> Unit = {
        BookDetailsChaptersGrid(
            bookName = bookName,
            chapters = state.chapters,
            areAllChaptersRead = state.areAllChaptersRead,
            transitionScopes = transitionScopes,
            onChapterClick = { chapterNumber -> onEvent(BookDetailsUiEvent.OnChapterClick(chapterNumber)) },
            onToggleAllClick = {
                // Why: unmarking a finished book throws its whole progress away, so that direction asks first.
                if (state.areAllChaptersRead) {
                    isConfirmingUnmarkAll = true
                } else {
                    onEvent(BookDetailsUiEvent.OnToggleAllChapters)
                }
            },
        )
    }
    // Why: a sync can unmark a chapter while the dialog is open, and confirming would then mark the whole book read.
    LaunchedEffect(state.areAllChaptersRead) {
        if (!state.areAllChaptersRead) isConfirmingUnmarkAll = false
    }
    if (isConfirmingUnmarkAll && state.areAllChaptersRead) {
        AppAlertDialog(
            title = androidStringResource(R.string.book_details_unmark_all_title),
            text = pluralStringResource(
                R.plurals.book_details_unmark_all_message,
                state.totalChaptersCount,
                state.totalChaptersCount,
                bookName,
            ),
            confirmText = androidStringResource(R.string.book_details_unmark_all_confirm),
            onConfirm = {
                isConfirmingUnmarkAll = false
                onEvent(BookDetailsUiEvent.OnToggleAllChapters)
            },
            dismissText = androidStringResource(R.string.book_details_unmark_all_cancel),
            onDismiss = { isConfirmingUnmarkAll = false },
            isDestructive = true,
        )
    }
    val windowInfo = LocalWindowInfo.current
    val windowWidth = with(LocalDensity.current) { windowInfo.containerSize.width.toDp() }
    // Why: a flip phone folds too, but is too narrow for two halves of two columns.
    val tabletopFold = rememberWindowFold()?.takeIf { fold ->
        fold.isTabletop && !isInSidePanel && windowWidth >= twoColumnsMinWidth
    }
    if (tabletopFold != null) {
        BookDetailsTabletopLayout(
            modifier = modifier,
            fold = tabletopFold,
            progressCard = progressCard,
            synopsisSection = synopsisSection,
            chaptersGrid = chaptersGrid,
        )
        return
    }
    BoxWithConstraints(modifier = modifier.padding(horizontal = 16.dp)) {
        // Why: a panel holds one readable column, however wide the window leaves it.
        val isTwoColumns = !isInSidePanel && maxWidth > twoColumnsMinWidth
        val itemMaxWidth = if (isInSidePanel) sidePanelContentMaxWidth else contentMaxWidth
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 16.dp,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (isTwoColumns) {
                centeredItem(
                    key = "two_columns",
                    maxWidth = itemMaxWidth,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(24.dp),
                        ) {
                            progressCard()
                            synopsisSection()
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            chaptersGrid()
                        }
                    }
                }
            } else {
                centeredItem(
                    key = "progress_card",
                    maxWidth = itemMaxWidth,
                    content = progressCard,
                )
                centeredItem(
                    key = "synopsis",
                    maxWidth = itemMaxWidth,
                    content = synopsisSection,
                )
                centeredItem(
                    key = "chapters",
                    maxWidth = itemMaxWidth,
                    content = chaptersGrid,
                )
            }
        }
    }
}

private fun LazyListScope.centeredItem(
    key: String,
    maxWidth: Dp,
    content: @Composable () -> Unit,
) {
    item(key = key) {
        Column(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth(),
        ) {
            content()
        }
    }
}
