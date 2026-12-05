package com.quare.bibleplanner.android.navigation.root

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isBackPressed
import androidx.compose.ui.input.pointer.isForwardPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.NavigationForwardHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.quare.bibleplanner.android.designsystem.fold.LocalWindowFold
import com.quare.bibleplanner.android.designsystem.fold.WindowFoldOrientation
import com.quare.bibleplanner.android.designsystem.fold.foldLayoutMinWidth
import com.quare.bibleplanner.android.designsystem.fold.rememberWindowFoldReading
import com.quare.bibleplanner.android.designsystem.layout.LocalIsWideLayout
import com.quare.bibleplanner.android.designsystem.layout.bottomPadding
import com.quare.bibleplanner.android.designsystem.layout.mainContentBottomInsetPx
import com.quare.bibleplanner.android.designsystem.transition.LocalSharedTransitionScope
import com.quare.bibleplanner.android.navigation.root.scene.StudyPanelFoldSplit
import com.quare.bibleplanner.android.navigation.root.strategy.BookPanelSceneStrategy
import com.quare.bibleplanner.android.navigation.root.strategy.SheetSceneStrategy
import com.quare.bibleplanner.android.navigation.root.strategy.StudyPanelSceneStrategy
import com.quare.bibleplanner.android.navigation.root.strategy.VerseSelectionSceneStrategy
import com.quare.bibleplanner.android.navigation.transition.rememberNavigationTransitions
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.navigationSavedStateConfiguration
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.resolveText
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackDestination
import org.koin.compose.koinInject

// Why: the width the day or the reader needs before its study opens beside it instead of over it.
private val studyPanelMinWidth = 700.dp
private val bookPanelMinWidth = 840.dp
private val bookPanelMinHeight = 480.dp
private val bookListPaneDefaultWidth = 480.dp
private val bookPaneMinWidth = 280.dp

/*
 * Why: the native Android host of the shared back stack, which replaces RootAppNavDisplay on Android: it follows the
 * Navigator's commands, tracks each destination, keeps the stack across activity recreation, lays the entries out as
 * sheets, dialogs and the wide study and verse selection panes, and shows the app's snackbar. The screens come from
 * entryFor, the native entries, and what sits over them (the study and update cards) from the two overlay slots, drawn
 * below and above the snackbar as RootAppNavDisplay draws them.
 */
@Composable
fun AndroidRootNavDisplay(
    entryFor: (NavKey) -> NavEntry<NavKey>,
    readingFraction: Float,
    readingFractionRange: ClosedFloatingPointRange<Float>,
    onReadingFractionCommit: (Float) -> Unit,
    modifier: Modifier = Modifier,
    overlaysBelowSnackbar: @Composable BoxScope.(isWide: Boolean, bottomInsetPx: () -> Float) -> Unit = { _, _ -> },
    overlaysAboveSnackbar: @Composable BoxScope.(isWide: Boolean, bottomInsetPx: () -> Float) -> Unit = { _, _ -> },
) {
    val appBackStack = koinInject<AppBackStack>()
    val savedBackStack = rememberNavBackStack(navigationSavedStateConfiguration, MainNavRoute)
    SavedBackStackEffect(
        appBackStack = appBackStack,
        savedBackStack = savedBackStack,
    )
    val backStack by appBackStack.entries.collectAsState()
    val canNavigateForward by appBackStack.canNavigateForward.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    // Why: the remembered study panel strategy keeps calling the latest commit, not the first one it was built with.
    val currentOnReadingFractionCommit by rememberUpdatedState(onReadingFractionCommit)
    TrackDestinationEffect(backStack.lastOrNull())
    AppSnackbarEffect(snackbarHostState)
    NavigationForwardHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isForwardEnabled = canNavigateForward,
        onForwardCompleted = appBackStack::navigateForward,
    )
    val foldReading = rememberWindowFoldReading()
    val fold = foldReading.fold
    /*
     * Why: a recreated activity (a theme or font change) draws its first frames before the fold is read. Saved, the
     * last posture keeps those frames from calling a tabletop window wide and opening a study panel beside a screen,
     * or from calling a window under 700dp half opened like a book narrow and closing the study beside a screen.
     */
    var wasTabletop by rememberSaveable { mutableStateOf(false) }
    var wasBookHalfOpened by rememberSaveable { mutableStateOf(false) }
    val isTabletop = if (foldReading.isKnown) fold?.isTabletop == true else wasTabletop
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .mouseBackForwardNavigation(),
    ) {
        /*
         * Why: a book opens beside the list from the expanded width class on a window tall enough for both, which
         * leaves a phone on its side out. A window lying off-center across a hinge keeps the default split unless
         * both sides fit a pane.
         */
        val minPaneWidthPx = with(LocalDensity.current) { bookPaneMinWidth.roundToPx() }
        val bookFold = fold?.takeIf {
            it.orientation == WindowFoldOrientation.VERTICAL &&
                maxWidth >= foldLayoutMinWidth &&
                it.bounds.left >= minPaneWidthPx &&
                constraints.maxWidth - it.bounds.right >= minPaneWidthPx
        }
        /*
         * Why: standing like a laptop, a screen splits at the hinge into what is read and what is touched instead of
         * getting a study panel beside it. Half opened like a book, the two sides of the hinge are two panes even on
         * a window under the usual width.
         */
        val isBookHalfOpened = if (foldReading.isKnown) bookFold?.isHalfOpened == true else wasBookHalfOpened
        SideEffect {
            if (foldReading.isKnown) {
                wasTabletop = isTabletop
                wasBookHalfOpened = isBookHalfOpened
            }
        }
        val isWide = !isTabletop && (maxWidth > studyPanelMinWidth || isBookHalfOpened)
        // Why: standing like a laptop, a book takes the whole window and splits it at the hinge instead.
        val isBookPanelEnabled = !isTabletop &&
            ((maxWidth >= bookPanelMinWidth && maxHeight >= bookPanelMinHeight) || bookFold?.isHalfOpened == true)
        /*
         * Why: on a foldable opened like a book the hinge is the line between the list and the book. The fold's bounds
         * are in the window's left-to-right pixels, while the list is laid out from the start edge.
         */
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        val bookListPaneWidth = bookFold?.let { verticalFold ->
            val listPaneWidthPx = if (layoutDirection == LayoutDirection.Ltr) {
                verticalFold.bounds.left
            } else {
                constraints.maxWidth - verticalFold.bounds.right
            }
            with(density) { listPaneWidthPx.coerceAtLeast(0).toDp() }
        } ?: bookListPaneDefaultWidth
        val bookPaneGap = bookFold?.let { with(density) { it.bounds.width.toDp() } } ?: 0.dp
        // Why: a study beside the day or the reader meets it at the same hinge as a book meets the list.
        val studyPanelFoldSplit = bookFold?.let {
            StudyPanelFoldSplit(
                mainPaneWidth = bookListPaneWidth,
                gap = bookPaneGap,
            )
        }
        val displayBackStack = rememberDisplayBackStack(
            isWide = isWide,
            backStack = backStack,
            appBackStack = appBackStack,
        )
        // Why: after rememberDisplayBackStack, so the stack knows this window's width before a command runs.
        NavigationCommandCollector(appBackStack)
        val displayedEntryCount = displayBackStack.size
        /*
         * Why: NavDisplay calls back once per entry the scene leaves, and navigateBack already pops the study with
         * the entry beside it, so the later calls must pop nothing. The size is read from the StateFlow because the
         * collected state only catches up after these synchronous calls.
         */
        val onNavigateBack: () -> Unit = {
            if (appBackStack.entries.value.size >= displayedEntryCount) {
                appBackStack.navigateBack()
            }
        }
        val navigationTransitions = rememberNavigationTransitions()
        val bottomInsetPx = mainContentBottomInsetPx()
        CompositionLocalProvider(
            LocalIsWideLayout provides isWide,
            LocalWindowFold provides fold,
        ) {
            SharedTransitionLayout {
                CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                    NavDisplay(
                        backStack = displayBackStack,
                        onBack = onNavigateBack,
                        sceneStrategies = listOf(
                            SheetSceneStrategy(),
                            DialogSceneStrategy(),
                            remember(isWide, readingFraction, readingFractionRange, studyPanelFoldSplit) {
                                StudyPanelSceneStrategy(
                                    isWide = isWide,
                                    readingFraction = readingFraction,
                                    readingFractionRange = readingFractionRange,
                                    foldSplit = studyPanelFoldSplit,
                                    onReadingFractionCommit = { fraction -> currentOnReadingFractionCommit(fraction) },
                                )
                            },
                            remember(isWide) { VerseSelectionSceneStrategy(isWide = isWide) },
                            remember(
                                isBookPanelEnabled,
                                bookListPaneWidth,
                                bookPaneGap,
                            ) {
                                BookPanelSceneStrategy(
                                    isEnabled = isBookPanelEnabled,
                                    listPaneWidth = bookListPaneWidth,
                                    paneGap = bookPaneGap,
                                )
                            },
                        ),
                        sharedTransitionScope = this@SharedTransitionLayout,
                        transitionSpec = { navigationTransitions.createForwardTransition() },
                        popTransitionSpec = { navigationTransitions.createBackwardTransition() },
                        predictivePopTransitionSpec = { swipeEdge ->
                            navigationTransitions.createPredictiveBackTransition(swipeEdge = swipeEdge)
                        },
                        entryDecorators = listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                            rememberViewModelStoreNavEntryDecorator(),
                        ),
                        entryProvider = entryFor,
                    )
                }
            }
            overlaysBelowSnackbar(this@BoxWithConstraints, isWide, bottomInsetPx)
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .bottomPadding(heightPx = bottomInsetPx),
            )
            overlaysAboveSnackbar(this@BoxWithConstraints, isWide, bottomInsetPx)
        }
    }
}

@Composable
private fun TrackDestinationEffect(currentNavKey: NavKey?) {
    val trackDestination = koinInject<TrackDestination>()
    LaunchedEffect(currentNavKey) {
        currentNavKey?.let(trackDestination::invoke)
    }
}

/*
 * Why: collect, not ActionCollector's collectLatest, so a new message waits for the one showing instead of cancelling
 * it, as AppSnackbarController's queue promises.
 */
@Composable
private fun AppSnackbarEffect(snackbarHostState: SnackbarHostState) {
    val appSnackbarController = koinInject<AppSnackbarController>()
    LaunchedEffect(appSnackbarController, snackbarHostState) {
        appSnackbarController.messages.collect { message ->
            snackbarHostState.showSnackbar(
                message = message.resolveText(),
                withDismissAction = message.isDismissible,
            )
        }
    }
}

@Composable
private fun NavigationCommandCollector(appBackStack: AppBackStack) {
    val navigator = koinInject<Navigator>()
    LaunchedEffect(appBackStack, navigator) {
        appBackStack.follow(navigator.commands)
    }
}

/*
 * Why: the shared back stack is a process-wide single, so each new composition starts from its own saved routes: a
 * recreated activity gets its screens back, and a fresh one (even in a process that is still alive, such as one kept
 * by the audio service) starts from MainNavRoute.
 */
@Composable
private fun SavedBackStackEffect(
    appBackStack: AppBackStack,
    savedBackStack: MutableList<NavKey>,
) {
    // Why: restored during composition so the first frame already draws the saved screen.
    remember(appBackStack, savedBackStack) {
        appBackStack.restore(savedBackStack.toList())
    }
    LaunchedEffect(appBackStack, savedBackStack) {
        appBackStack.entries.collect { routes ->
            if (savedBackStack.toList() != routes) {
                savedBackStack.clear()
                savedBackStack.addAll(routes)
            }
        }
    }
}

// Why: a mouse's back and forward buttons move through the stack, as on a desktop or a Chromebook.
@Composable
private fun Modifier.mouseBackForwardNavigation(): Modifier {
    val dispatcherOwner = LocalNavigationEventDispatcherOwner.current
    val navigationInput = remember { DirectNavigationEventInput() }
    DisposableEffect(dispatcherOwner, navigationInput) {
        val dispatcher = dispatcherOwner?.navigationEventDispatcher
        dispatcher?.addInput(navigationInput)
        onDispose { dispatcher?.removeInput(navigationInput) }
    }
    return pointerInput(dispatcherOwner) {
        if (dispatcherOwner == null) return@pointerInput
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.type == PointerEventType.Press) {
                    if (event.buttons.isBackPressed) {
                        navigationInput.backCompleted()
                    } else if (event.buttons.isForwardPressed) {
                        navigationInput.forwardCompleted()
                    }
                }
            }
        }
    }
}
