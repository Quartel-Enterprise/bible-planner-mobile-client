package com.quare.bibleplanner.nativeui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.AnnotationsNavRoute
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.ChapterListeningPlayerNavRoute
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.ChatNavRoute
import com.quare.bibleplanner.core.model.route.CropPhotoNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DayStudyNavRoute
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.ReleaseNotesNavRoute
import com.quare.bibleplanner.core.model.route.VerseSelectionNavRoute
import com.quare.bibleplanner.core.model.route.getChapterStudyPane
import com.quare.bibleplanner.core.model.route.getDayStudyDetailPane
import com.quare.bibleplanner.core.model.route.getDayStudyMainPane
import com.quare.bibleplanner.core.model.route.getReaderPane
import com.quare.bibleplanner.core.model.route.getSheetPane
import com.quare.bibleplanner.core.navigation.NativeEntryProvider
import com.quare.bibleplanner.core.navigation.slot.RootDayCompletionBanner
import com.quare.bibleplanner.feature.releasenotes.presentation.nativescreen.ReleaseNotesNativeRoot
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.verseSelectionEntryMetadata
import com.quare.bibleplanner.ui.utils.LocalIsWideLayout
import com.quare.bibleplanner.ui.utils.ReserveBottomOverlayHeightEffect
import com.quare.bibleplanner.ui.utils.sheet.SheetExitAnimationEffect
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

internal class IosNativeEntryProvider(
    private val screenFactory: NativeScreenFactory,
) : NativeEntryProvider {
    private val sheetEntries = IosNativeSheetEntries(screenFactory)

    override fun entryFor(key: NavKey): NavEntry<NavKey>? = when (key) {
        is ReleaseNotesNavRoute -> NavEntry(key) {
            val uriHandler = LocalUriHandler.current
            ReleaseNotesNativeRoot(openUrl = { url -> uriHandler.openUri(url) })
        }

        // Why: the study panel scene puts the day study beside an entry that carries this metadata on wide screens.
        is DayNavRoute -> NavEntry<NavKey>(
            key = key,
            metadata = getDayStudyMainPane(),
        ) {
            NativeWideLayoutContent(key = DAY_KEY) { isWide ->
                screenFactory.createDayScreen(
                    route = key,
                    isWide = isWide,
                )
            }
        }

        is PaywallNavRoute -> NavEntry(key) {
            NativeScreenContent(
                key = PAYWALL_KEY,
                createScreen = { screenFactory.createPaywallScreen(key) },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Why: the verse selection and study panel scenes find the reader by this metadata.
        is ReadNavRoute -> NavEntry<NavKey>(
            key = key,
            metadata = getReaderPane(),
        ) {
            NativeReadContent(route = key)
        }

        is ChapterListeningPlayerNavRoute -> NavEntry<NavKey>(
            key = key,
            metadata = getSheetPane(),
        ) {
            NativeListeningPlayerContent()
        }

        // Why: the shared entry's metadata, so the scene still places the panel and the swap stays instant.
        VerseSelectionNavRoute -> NavEntry<NavKey>(
            key = key,
            metadata = verseSelectionEntryMetadata,
        ) {
            NativeVerseSelectionContent()
        }

        is BookDetailsNavRoute -> NavEntry(key) {
            NativeScreenContent(
                key = BOOK_DETAILS_KEY,
                createScreen = { screenFactory.createBookDetailsScreen(key) },
                modifier = Modifier.fillMaxSize(),
            )
        }

        is AnnotationsNavRoute -> NavEntry(key) {
            NativeScreenContent(
                key = ANNOTATIONS_KEY,
                createScreen = screenFactory::createAnnotationsScreen,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Why: the study panel scene puts the chapter study beside the reader by this metadata on wide screens.
        is ChapterStudyNavRoute -> NavEntry<NavKey>(
            key = key,
            metadata = getChapterStudyPane(),
        ) {
            NativeWideLayoutContent(key = CHAPTER_STUDY_KEY) { isWide ->
                screenFactory.createChapterStudyScreen(
                    route = key,
                    isWide = isWide,
                )
            }
        }

        // Why: the study panel scene puts the day study beside the day by this metadata on wide screens.
        is DayStudyNavRoute -> NavEntry<NavKey>(
            key = key,
            metadata = getDayStudyDetailPane(),
        ) {
            NativeWideLayoutContent(key = DAY_STUDY_KEY) { isWide ->
                screenFactory.createDayStudyScreen(
                    route = key,
                    isWide = isWide,
                )
            }
        }

        is ChatNavRoute -> NavEntry(key) {
            NativeChatContent(route = key)
        }

        is CropPhotoNavRoute -> NavEntry(key) {
            NativeScreenContent(
                key = CROP_PHOTO_KEY,
                createScreen = { screenFactory.createCropPhotoScreen(key) },
                modifier = Modifier.fillMaxSize(),
            )
        }

        else -> sheetEntries.entryFor(key)
    }

    @Composable
    private fun NativeWideLayoutContent(
        key: String,
        createScreen: (isWide: Boolean) -> NativeWideLayoutScreen,
    ) {
        // Why: handed to the screen as it is built, since WideLayoutEffect only reaches it after the first frame.
        val isWide = LocalIsWideLayout.current
        val screen = rememberNativeScreen(key = key) { createScreen(isWide) }
        WideLayoutEffect(screen)
        NativeScreenContent(
            screen = screen,
            modifier = Modifier.fillMaxSize(),
        )
    }

    @Composable
    private fun NativeReadContent(route: ReadNavRoute) {
        val hostedScreen = rememberNativeScreen(key = READ_KEY) {
            val host = NativeReadHost()
            HostedReadScreen(
                host = host,
                screen = screenFactory.createReadScreen(
                    route = route,
                    host = host,
                ),
            )
        }
        val host = hostedScreen.host
        WideLayoutEffect(hostedScreen.screen)
        val density = LocalDensity.current
        // Why: reads the host's state inside the lambda, so the reservation follows the bar instead of its first height.
        ReserveBottomOverlayHeightEffect {
            with(density) { host.bottomBarHeightPoints.dp.toPx() }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            NativeScreenContent(
                screen = hostedScreen,
                modifier = Modifier.fillMaxSize(),
            )
            host.dayCompletionBanner?.let { day ->
                val navigationBarPadding = WindowInsets.navigationBars
                    .asPaddingValues()
                    .calculateBottomPadding()
                RootDayCompletionBanner.Content(
                    day = day,
                    onDismissRequest = hostedScreen.screen::onDayCompletionBannerDismissed,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = BANNER_HORIZONTAL_PADDING.dp)
                        .padding(
                            bottom = maxOf(
                                host.bottomBarHeightPoints.dp,
                                navigationBarPadding,
                            ) + BANNER_BOTTOM_SPACING.dp,
                        ),
                )
            }
        }
    }

    @Composable
    private fun NativeChatContent(route: ChatNavRoute) {
        val hostedScreen = rememberNativeScreen(key = CHAT_KEY) {
            val host = NativeBottomOverlayHost()
            HostedChatScreen(
                host = host,
                screen = screenFactory.createChatScreen(
                    route = route,
                    host = host,
                ),
            )
        }
        val host = hostedScreen.host
        val density = LocalDensity.current
        // Why: keeps the root snackbars above the composer; reads the host's state inside the lambda to follow it.
        ReserveBottomOverlayHeightEffect {
            with(density) { host.heightPoints.dp.toPx() }
        }
        NativeScreenContent(
            screen = hostedScreen,
            modifier = Modifier.fillMaxSize(),
        )
    }

    @Composable
    private fun NativeListeningPlayerContent() {
        val screen = rememberNativeScreen(key = LISTENING_PLAYER_KEY) { screenFactory.createListeningPlayerScreen() }
        // Why: the sheet scene keeps the entry until the native sheet has slid away, as it does for a Compose sheet.
        SheetExitAnimationEffect(
            animateOut = {
                suspendCancellableCoroutine { continuation ->
                    screen.dismissSheet {
                        if (continuation.isActive) continuation.resume(Unit)
                    }
                }
            },
            animateBackIn = { screen.presentSheet() },
        )
        // Why: the view only presents the sheet over the whole window, so it takes no room nor touches of its own.
        NativeScreenContent(
            screen = screen,
            modifier = Modifier.size(1.dp),
        )
    }

    @Composable
    private fun NativeVerseSelectionContent() {
        val hostedScreen = rememberNativeScreen(key = VERSE_SELECTION_KEY) {
            val host = NativeVerseSelectionHost()
            HostedVerseSelectionScreen(
                host = host,
                screen = screenFactory.createVerseSelectionScreen(host),
            )
        }
        WideLayoutEffect(hostedScreen.screen)
        val isWide = LocalIsWideLayout.current
        // Why: one call for both layouts, so a width change resizes the hosted view instead of hosting it again.
        BoxWithConstraints(modifier = if (isWide) Modifier.fillMaxSize() else Modifier.fillMaxWidth()) {
            val panelModifier = if (isWide) {
                Modifier.fillMaxSize()
            } else {
                /*
                 * Why: at least a point until SwiftUI reports its height, so the hosted view is laid out to measure.
                 * The floor goes last: coerceIn would throw when tiny constraints put the cap under it.
                 */
                Modifier.fillMaxWidth().height(
                    hostedScreen.host.panelHeightPoints.dp
                        .coerceAtMost(maxHeight * NARROW_PANEL_MAX_HEIGHT_FRACTION)
                        .coerceAtLeast(MIN_PANEL_HEIGHT.dp),
                )
            }
            NativeScreenContent(
                screen = hostedScreen,
                modifier = panelModifier,
            )
        }
    }

    private companion object {
        const val LISTENING_PLAYER_KEY = "native_listening_player_screen"
        const val DAY_KEY = "native_day_screen"
        const val PAYWALL_KEY = "native_paywall_screen"
        const val READ_KEY = "native_read_screen"
        const val BANNER_HORIZONTAL_PADDING = 12
        const val BANNER_BOTTOM_SPACING = 12
        const val VERSE_SELECTION_KEY = "native_verse_selection_screen"
        const val MIN_PANEL_HEIGHT = 1
        const val NARROW_PANEL_MAX_HEIGHT_FRACTION = 0.9f
        const val BOOK_DETAILS_KEY = "native_book_details_screen"
        const val ANNOTATIONS_KEY = "native_annotations_screen"
        const val CHAPTER_STUDY_KEY = "native_chapter_study_screen"
        const val DAY_STUDY_KEY = "native_day_study_screen"
        const val CHAT_KEY = "native_chat_screen"
        const val CROP_PHOTO_KEY = "native_crop_photo_screen"
    }
}

// Why: these keep the host beside the screen in the entry's ViewModelStore, so both live exactly as long as the entry.
private class HostedReadScreen(
    val host: NativeReadHost,
    val screen: NativeReadScreen,
) : NativeScreen by screen

private class HostedChatScreen(
    val host: NativeBottomOverlayHost,
    screen: NativeScreen,
) : NativeScreen by screen

// Why: keeps the host beside the panel in the entry's ViewModelStore, so both live exactly as long as the entry.
private class HostedVerseSelectionScreen(
    val host: NativeVerseSelectionHost,
    val screen: NativeVerseSelectionScreen,
) : NativeScreen by screen
