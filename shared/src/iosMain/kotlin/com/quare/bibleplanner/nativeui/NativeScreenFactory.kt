package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute

/*
 * Why: implemented in Swift, one function per screen drawn in SwiftUI, so Kotlin decides where each one shows and
 * Swift fails to compile when it misses one.
 */
interface NativeScreenFactory {
    fun createReadingPlanScreen(): NativeScreen

    fun createBooksScreen(): NativeScreen

    fun createDayScreen(route: DayNavRoute): NativeDayScreen

    fun createReadScreen(
        route: ReadNavRoute,
        host: NativeReadHost,
    ): NativeReadScreen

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
}
