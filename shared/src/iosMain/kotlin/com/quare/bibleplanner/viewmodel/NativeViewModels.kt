package com.quare.bibleplanner.viewmodel

import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.model.route.InAppUpdateNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.applanguage.presentation.AppLanguageViewModel
import com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel.BookDetailsViewModel
import com.quare.bibleplanner.feature.books.presentation.viewmodel.BooksViewModel
import com.quare.bibleplanner.feature.contactsupport.presentation.viewmodel.ContactSupportViewModel
import com.quare.bibleplanner.feature.day.presentation.viewmodel.DayViewModel
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.viewmodel.DayReadingCompleteViewModel
import com.quare.bibleplanner.feature.inappupdate.presentation.InAppUpdateViewModel
import com.quare.bibleplanner.feature.main.presentation.viewmodel.MainScreenViewModel
import com.quare.bibleplanner.feature.profile.presentation.viewmodel.ProfileViewModel
import com.quare.bibleplanner.feature.read.presentation.ReadViewModel
import com.quare.bibleplanner.feature.read.presentation.appearance.ReaderAppearanceViewModel
import com.quare.bibleplanner.feature.read.presentation.listening.ReadListeningViewModel
import com.quare.bibleplanner.feature.read.presentation.listening.player.ChapterListeningPlayerViewModel
import com.quare.bibleplanner.feature.readingplan.presentation.viewmodel.ReadingPlanViewModel
import com.quare.bibleplanner.feature.themeselection.presentation.ThemeSelectionViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/*
 * Why: the composition root builds each SwiftUI screen's ViewModelHolder, so Swift never passes a KClass nor
 * reaches Koin. Each screen keeps its holder and clears it when the screen goes away.
 */
object NativeViewModels {
    // Why: Koin throws when it isn't started or can't build the ViewModel; without @Throws that terminates the app.
    @Throws(Exception::class)
    fun createReadingPlan(): ViewModelHolder<ReadingPlanViewModel> = ViewModelHolder(ReadingPlanViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    @Throws(Exception::class)
    fun createBooks(): ViewModelHolder<BooksViewModel> = ViewModelHolder(BooksViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    @Throws(Exception::class)
    fun createRead(route: ReadNavRoute): ViewModelHolder<ReadViewModel> = ViewModelHolder(ReadViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route) }
    }

    @Throws(Exception::class)
    fun createReadListening(route: ReadNavRoute): ViewModelHolder<ReadListeningViewModel> =
        ViewModelHolder(ReadListeningViewModel::class) {
            KoinPlatform.getKoin().get { parametersOf(route) }
        }

    @Throws(Exception::class)
    fun createListeningPlayer(): ViewModelHolder<ChapterListeningPlayerViewModel> =
        ViewModelHolder(ChapterListeningPlayerViewModel::class) {
            KoinPlatform.getKoin().get()
        }

    @Throws(Exception::class)
    fun createMain(): ViewModelHolder<MainScreenViewModel> = ViewModelHolder(MainScreenViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    @Throws(Exception::class)
    fun createDay(route: DayNavRoute): ViewModelHolder<DayViewModel> = ViewModelHolder(DayViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route) }
    }

    @Throws(Exception::class)
    fun createProfile(): ViewModelHolder<ProfileViewModel> = ViewModelHolder(ProfileViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    @Throws(Exception::class)
    fun createThemeSelection(): ViewModelHolder<ThemeSelectionViewModel> =
        ViewModelHolder(ThemeSelectionViewModel::class) {
            KoinPlatform.getKoin().get()
        }

    @Throws(Exception::class)
    fun createAppLanguage(): ViewModelHolder<AppLanguageViewModel> = ViewModelHolder(AppLanguageViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    @Throws(Exception::class)
    fun createContactSupport(): ViewModelHolder<ContactSupportViewModel> =
        ViewModelHolder(ContactSupportViewModel::class) {
            KoinPlatform.getKoin().get()
        }

    @Throws(Exception::class)
    fun createReaderAppearance(): ViewModelHolder<ReaderAppearanceViewModel> =
        ViewModelHolder(ReaderAppearanceViewModel::class) {
            KoinPlatform.getKoin().get()
        }

    @Throws(Exception::class)
    fun createBookDetails(route: BookDetailsNavRoute): ViewModelHolder<BookDetailsViewModel> =
        ViewModelHolder(BookDetailsViewModel::class) {
            KoinPlatform.getKoin().get { parametersOf(route) }
        }

    @Throws(Exception::class)
    fun createDayReadingComplete(route: DayReadingCompleteNavRoute): ViewModelHolder<DayReadingCompleteViewModel> =
        ViewModelHolder(DayReadingCompleteViewModel::class) {
            KoinPlatform.getKoin().get { parametersOf(route) }
        }

    @Throws(Exception::class)
    fun createInAppUpdate(route: InAppUpdateNavRoute): ViewModelHolder<InAppUpdateViewModel> =
        ViewModelHolder(InAppUpdateViewModel::class) {
            KoinPlatform.getKoin().get { parametersOf(route) }
        }
}
