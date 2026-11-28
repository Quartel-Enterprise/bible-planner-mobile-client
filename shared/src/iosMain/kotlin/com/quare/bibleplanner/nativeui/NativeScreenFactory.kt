package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.model.route.InAppUpdateNavRoute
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

    fun createReaderAppearanceScreen(): NativeReaderAppearanceScreen

    fun createBookDetailsScreen(route: BookDetailsNavRoute): NativeScreen

    fun createDayReadingCompleteScreen(route: DayReadingCompleteNavRoute): NativeSheetScreen

    fun createInAppUpdateScreen(route: InAppUpdateNavRoute): NativeSheetScreen
}
