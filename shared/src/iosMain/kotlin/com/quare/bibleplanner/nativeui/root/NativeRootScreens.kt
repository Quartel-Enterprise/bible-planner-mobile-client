package com.quare.bibleplanner.nativeui.root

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
import com.quare.bibleplanner.nativeui.IosNativeSheetEntries
import com.quare.bibleplanner.nativeui.NativeBottomOverlayHost
import com.quare.bibleplanner.nativeui.NativeReadHost
import com.quare.bibleplanner.nativeui.NativeScreen
import com.quare.bibleplanner.nativeui.NativeScreenFactory
import com.quare.bibleplanner.nativeui.NativeVerseSelectionHost

/*
 * Why: the SwiftUI root builds each route's screen from the same NativeScreenFactory functions as
 * IosNativeEntryProvider, without the Compose entry around it. A screen with a bar at its bottom (the reader's, the
 * chat's composer) reports its height through onBottomOverlayHeightChange, so the root keeps its snackbar above it.
 */
internal class NativeRootScreens(
    private val screenFactory: NativeScreenFactory,
) {
    private val sheetEntries = IosNativeSheetEntries(screenFactory)

    // Why: the listening player presents its own sheet, so it is an overlay too, though not a NativeSheetScreen.
    fun isOverlay(route: NavKey): Boolean = route is ChapterListeningPlayerNavRoute || sheetEntries.hasSheet(route)

    // Why: the player presents from its own view, which UIKit refuses while a sheet below it is still presented.
    fun isHidingOverlaysBelow(route: NavKey): Boolean = route is ChapterListeningPlayerNavRoute

    fun create(
        route: NavKey,
        isWide: Boolean,
        onPanelHeightChange: (Double) -> Unit,
        onBottomOverlayHeightChange: (Double) -> Unit,
    ): NativeScreen? = when (route) {
        is DayNavRoute -> screenFactory.createDayScreen(
            route = route,
            isWide = isWide,
        )

        is PaywallNavRoute -> screenFactory.createPaywallScreen(route)

        is ReadNavRoute -> screenFactory.createReadScreen(
            route = route,
            host = NativeReadHost(onBottomBarHeightReported = onBottomOverlayHeightChange),
        )

        is ChapterListeningPlayerNavRoute -> screenFactory.createListeningPlayerScreen()

        VerseSelectionNavRoute -> screenFactory.createVerseSelectionScreen(
            NativeVerseSelectionHost(onPanelHeightReported = onPanelHeightChange),
        )

        is BookDetailsNavRoute -> screenFactory.createBookDetailsScreen(route)

        is AnnotationsNavRoute -> screenFactory.createAnnotationsScreen()

        is ChapterStudyNavRoute -> screenFactory.createChapterStudyScreen(
            route = route,
            isWide = isWide,
        )

        is DayStudyNavRoute -> screenFactory.createDayStudyScreen(
            route = route,
            isWide = isWide,
        )

        is ChatNavRoute -> screenFactory.createChatScreen(
            route = route,
            host = NativeBottomOverlayHost(onHeightReported = onBottomOverlayHeightChange),
        )

        is CropPhotoNavRoute -> screenFactory.createCropPhotoScreen(route)

        is ReleaseNotesNavRoute -> screenFactory.createReleaseNotesScreen()

        else -> sheetEntries.createSheetOrNull(route)
    }
}
