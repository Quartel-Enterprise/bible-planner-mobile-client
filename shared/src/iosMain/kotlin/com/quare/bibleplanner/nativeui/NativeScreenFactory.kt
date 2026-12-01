package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.ChatNavRoute
import com.quare.bibleplanner.core.model.route.CropPhotoNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.model.route.DayStudyNavRoute
import com.quare.bibleplanner.core.model.route.DeleteHighlightColorNavRoute
import com.quare.bibleplanner.core.model.route.DeleteNotesRoute
import com.quare.bibleplanner.core.model.route.DeleteVersionNavRoute
import com.quare.bibleplanner.core.model.route.InAppUpdateNavRoute
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.RenameDeviceNavRoute
import com.quare.bibleplanner.core.model.route.ShareVerseImageNavRoute
import com.quare.bibleplanner.core.model.route.ShareVerseNavRoute
import com.quare.bibleplanner.core.model.route.StudyUnlockNavRoute
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute

/*
 * Why: implemented in Swift, one function per screen drawn in SwiftUI, so Kotlin decides where each one shows and
 * Swift fails to compile when it misses one.
 */
interface NativeScreenFactory {
    fun createReadingPlanScreen(): NativeScreen

    fun createBooksScreen(): NativeScreen

    // Why: isWide is the root's width as the screen is built, so its first frame already lays out for it.
    fun createDayScreen(
        route: DayNavRoute,
        isWide: Boolean,
    ): NativeWideLayoutScreen

    // Why: the reader opens the chapter study beside itself by the root's width, as the day does.
    fun createReadScreen(
        route: ReadNavRoute,
        host: NativeReadHost,
    ): NativeWideLayoutScreen

    fun createListeningPlayerScreen(): NativeListeningPlayerScreen

    fun createProfileScreen(): NativeScreen

    fun createThemeSelectionScreen(): NativeSheetScreen

    fun createAppLanguageScreen(): NativeSheetScreen

    fun createContactSupportScreen(): NativeSheetScreen

    fun createLoginScreen(route: LoginNavRoute): NativeLoginScreen

    fun createLoginWarningScreen(route: LoginWarningNavRoute): NativeSheetScreen

    fun createLoginSyncNudgeScreen(): NativeSheetScreen

    fun createNotificationPermissionScreen(): NativeSheetScreen

    fun createBibleVersionScreen(): NativeSheetScreen

    fun createPendingBibleUpdatesScreen(): NativeSheetScreen

    fun createEditPlanStartDateScreen(): NativeSheetScreen

    fun createStudySuggestionScreen(): NativeSheetScreen

    fun createPaywallScreen(route: PaywallNavRoute): NativeScreen

    fun createPaywallTeaserScreen(route: PaywallTeaserNavRoute): NativeSheetScreen

    fun createStudyUnlockScreen(route: StudyUnlockNavRoute): NativeSheetScreen

    fun createAddNotesFreeWarningScreen(route: AddNotesFreeWarningNavRoute): NativeSheetScreen

    fun createCongratsScreen(): NativeSheetScreen

    fun createSubscriptionDetailsScreen(): NativeSheetScreen

    fun createDonationScreen(): NativeSheetScreen

    fun createPixQrScreen(): NativeSheetScreen

    fun createAccountDetailsScreen(): NativeSheetScreen

    fun createRenameDeviceScreen(route: RenameDeviceNavRoute): NativeSheetScreen

    fun createEditProfileScreen(): NativeSheetScreen

    fun createEditNameScreen(): NativeSheetScreen

    fun createEditPhotoSourceScreen(): NativeSheetScreen

    fun createLogoutScreen(): NativeSheetScreen

    fun createDeleteAccountScreen(): NativeSheetScreen

    fun createDeleteProgressScreen(): NativeSheetScreen

    fun createVerseSelectionScreen(host: NativeVerseSelectionHost): NativeVerseSelectionScreen

    fun createDeleteHighlightColorScreen(route: DeleteHighlightColorNavRoute): NativeSheetScreen

    fun createDeleteNotesScreen(route: DeleteNotesRoute): NativeSheetScreen

    fun createDeleteVersionScreen(route: DeleteVersionNavRoute): NativeSheetScreen

    fun createShareVerseScreen(route: ShareVerseNavRoute): NativeSheetScreen

    fun createShareVerseImageScreen(route: ShareVerseImageNavRoute): NativeSheetScreen

    fun createCropPhotoScreen(route: CropPhotoNavRoute): NativeScreen

    fun createExpandedPhotoScreen(): NativeSheetScreen

    fun createReaderAppearanceScreen(): NativeReaderAppearanceScreen

    fun createBookDetailsScreen(route: BookDetailsNavRoute): NativeScreen

    fun createDayReadingCompleteScreen(route: DayReadingCompleteNavRoute): NativeSheetScreen

    fun createInAppUpdateScreen(route: InAppUpdateNavRoute): NativeSheetScreen

    fun createAnnotationsScreen(): NativeScreen

    fun createReleaseNotesScreen(): NativeScreen

    fun createVerseNoteScreen(route: VerseNoteNavRoute): NativeSheetScreen

    fun createChapterStudyScreen(
        route: ChapterStudyNavRoute,
        isWide: Boolean,
    ): NativeWideLayoutScreen

    fun createDayStudyScreen(
        route: DayStudyNavRoute,
        isWide: Boolean,
    ): NativeWideLayoutScreen

    fun createDayStudyBackgroundGenerationScreen(host: NativeOverlayCardHost): NativeScreen

    fun createChatScreen(
        route: ChatNavRoute,
        host: NativeBottomOverlayHost,
    ): NativeScreen
}
