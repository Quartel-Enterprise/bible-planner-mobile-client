package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DayStudyNavRoute
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.RenameDeviceNavRoute
import com.quare.bibleplanner.core.model.route.StudyUnlockNavRoute
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute

/*
 * Why: implemented in Swift, one function per screen drawn in SwiftUI, so Kotlin decides where each one shows and
 * Swift fails to compile when it misses one.
 */
interface NativeScreenFactory {
    fun createReadingPlanScreen(): NativeScreen

    fun createBooksScreen(): NativeScreen

    fun createDayScreen(route: DayNavRoute): NativeWideLayoutScreen

    fun createReadScreen(
        route: ReadNavRoute,
        host: NativeReadHost,
    ): NativeReadScreen

    fun createListeningPlayerScreen(): NativeListeningPlayerScreen

    fun createProfileScreen(): NativeScreen

    fun createThemeSelectionScreen(): NativeSheetScreen

    fun createAppLanguageScreen(): NativeSheetScreen

    fun createContactSupportScreen(): NativeSheetScreen

    fun createPaywallScreen(route: PaywallNavRoute): NativeScreen

    fun createPaywallTeaserScreen(route: PaywallTeaserNavRoute): NativeSheetScreen

    fun createStudyUnlockScreen(route: StudyUnlockNavRoute): NativeSheetScreen

    fun createAddNotesFreeWarningScreen(route: AddNotesFreeWarningNavRoute): NativeSheetScreen

    fun createCongratsScreen(): NativeSheetScreen

    fun createSubscriptionDetailsScreen(close: () -> Unit): NativeSheetScreen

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

    fun createAnnotationsScreen(): NativeScreen

    fun createVerseNoteScreen(route: VerseNoteNavRoute): NativeSheetScreen

    fun createChapterStudyScreen(route: ChapterStudyNavRoute): NativeWideLayoutScreen

    fun createDayStudyScreen(route: DayStudyNavRoute): NativeWideLayoutScreen
}
