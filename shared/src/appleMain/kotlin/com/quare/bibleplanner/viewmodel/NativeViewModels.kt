package com.quare.bibleplanner.viewmodel

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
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
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.RenameDeviceNavRoute
import com.quare.bibleplanner.core.model.route.ShareVerseImageNavRoute
import com.quare.bibleplanner.core.model.route.ShareVerseNavRoute
import com.quare.bibleplanner.core.model.route.StudyUnlockNavRoute
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.accountdetails.presentation.viewmodel.AccountDetailsViewModel
import com.quare.bibleplanner.feature.accountdetails.presentation.viewmodel.RenameDeviceViewModel
import com.quare.bibleplanner.feature.addnotesfreewarning.presentation.viewmodel.AddNotesFreeWarningViewModel
import com.quare.bibleplanner.feature.applanguage.presentation.AppLanguageViewModel
import com.quare.bibleplanner.feature.bibleversion.presentation.BibleVersionViewModel
import com.quare.bibleplanner.feature.bibleversion.presentation.PendingBibleUpdatesViewModel
import com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel.BookDetailsViewModel
import com.quare.bibleplanner.feature.books.presentation.viewmodel.BooksViewModel
import com.quare.bibleplanner.feature.chapterstudy.presentation.viewmodel.ChapterStudyViewModel
import com.quare.bibleplanner.feature.chat.presentation.viewmodel.ChatViewModel
import com.quare.bibleplanner.feature.congrats.presentation.viewmodel.CongratsViewModel
import com.quare.bibleplanner.feature.contactsupport.presentation.viewmodel.ContactSupportViewModel
import com.quare.bibleplanner.feature.day.presentation.viewmodel.DayViewModel
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.viewmodel.DayReadingCompleteBannerViewModel
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.viewmodel.DayReadingCompleteViewModel
import com.quare.bibleplanner.feature.daystudy.presentation.viewmodel.DayStudyBackgroundGenerationViewModel
import com.quare.bibleplanner.feature.daystudy.presentation.viewmodel.DayStudyRouteViewModel
import com.quare.bibleplanner.feature.daystudy.presentation.viewmodel.DayStudyViewModel
import com.quare.bibleplanner.feature.deleteaccount.presentation.viewmodel.DeleteAccountViewModel
import com.quare.bibleplanner.feature.deletenotes.presentation.viewmodel.DeleteNotesViewModel
import com.quare.bibleplanner.feature.deleteprogress.presentation.viewmodel.DeleteAllProgressViewModel
import com.quare.bibleplanner.feature.deleteversion.presentation.viewmodel.DeleteVersionViewModel
import com.quare.bibleplanner.feature.donation.pixqr.presentation.PixQrViewModel
import com.quare.bibleplanner.feature.donation.presentation.DonationViewModel
import com.quare.bibleplanner.feature.editplanstartdate.presentation.viewmodel.EditPlanStartDateViewModel
import com.quare.bibleplanner.feature.editprofile.presentation.viewmodel.CropPhotoViewModel
import com.quare.bibleplanner.feature.editprofile.presentation.viewmodel.EditNameViewModel
import com.quare.bibleplanner.feature.editprofile.presentation.viewmodel.EditProfileViewModel
import com.quare.bibleplanner.feature.editprofile.presentation.viewmodel.ProfilePhotoViewModel
import com.quare.bibleplanner.feature.inappupdate.presentation.InAppUpdateViewModel
import com.quare.bibleplanner.feature.login.presentation.LoginViewModel
import com.quare.bibleplanner.feature.loginsyncnudge.presentation.viewmodel.LoginSyncNudgeViewModel
import com.quare.bibleplanner.feature.loginwarning.presentation.viewmodel.LoginWarningViewModel
import com.quare.bibleplanner.feature.logout.presentation.viewmodel.LogoutViewModel
import com.quare.bibleplanner.feature.main.presentation.viewmodel.MainScreenViewModel
import com.quare.bibleplanner.feature.notificationpermission.presentation.viewmodel.NotificationPermissionViewModel
import com.quare.bibleplanner.feature.paywall.presentation.viewmodel.PaywallViewModel
import com.quare.bibleplanner.feature.paywallteaser.presentation.viewmodel.PaywallTeaserViewModel
import com.quare.bibleplanner.feature.profile.presentation.viewmodel.ProfileViewModel
import com.quare.bibleplanner.feature.read.presentation.ReadViewModel
import com.quare.bibleplanner.feature.read.presentation.appearance.ReaderAppearanceViewModel
import com.quare.bibleplanner.feature.read.presentation.deletecolor.DeleteHighlightColorViewModel
import com.quare.bibleplanner.feature.read.presentation.listening.ReadListeningViewModel
import com.quare.bibleplanner.feature.read.presentation.listening.player.ChapterListeningPlayerViewModel
import com.quare.bibleplanner.feature.readingplan.presentation.viewmodel.ReadingPlanViewModel
import com.quare.bibleplanner.feature.releasenotes.presentation.viewmodel.ReleaseNotesViewModel
import com.quare.bibleplanner.feature.studysuggestion.presentation.viewmodel.StudySuggestionViewModel
import com.quare.bibleplanner.feature.studyunlock.presentation.viewmodel.StudyUnlockViewModel
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.viewmodel.SubscriptionDetailsViewModel
import com.quare.bibleplanner.feature.themeselection.presentation.ThemeSelectionViewModel
import com.quare.bibleplanner.feature.verse.addnote.presentation.VerseNoteViewModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.viewmodel.AnnotationsViewModel
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.VerseSelectionViewModel
import com.quare.bibleplanner.feature.verse.share.presentation.ShareVerseViewModel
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

    // Why: the player drawn inside the panel beside the reader, which never leaves the screen by itself.
    @Throws(Exception::class)
    fun createEmbeddedListeningPlayer(): ViewModelHolder<ChapterListeningPlayerViewModel> =
        ViewModelHolder(ChapterListeningPlayerViewModel::class) {
            KoinPlatform.getKoin().get { parametersOf(true) }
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
    fun createPaywall(route: PaywallNavRoute): ViewModelHolder<PaywallViewModel> =
        ViewModelHolder(PaywallViewModel::class) {
            KoinPlatform.getKoin().get { parametersOf(route) }
        }

    @Throws(Exception::class)
    fun createPaywallTeaser(route: PaywallTeaserNavRoute): ViewModelHolder<PaywallTeaserViewModel> =
        ViewModelHolder(PaywallTeaserViewModel::class) {
            KoinPlatform.getKoin().get { parametersOf(route) }
        }

    @Throws(Exception::class)
    fun createCongrats(): ViewModelHolder<CongratsViewModel> = ViewModelHolder(CongratsViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    @Throws(Exception::class)
    fun createStudyUnlock(route: StudyUnlockNavRoute): ViewModelHolder<StudyUnlockViewModel> =
        ViewModelHolder(StudyUnlockViewModel::class) {
            KoinPlatform.getKoin().get { parametersOf(route) }
        }

    @Throws(Exception::class)
    fun createAddNotesFreeWarning(route: AddNotesFreeWarningNavRoute): ViewModelHolder<AddNotesFreeWarningViewModel> =
        ViewModelHolder(AddNotesFreeWarningViewModel::class) {
            KoinPlatform.getKoin().get { parametersOf(route) }
        }

    @Throws(Exception::class)
    fun createSubscriptionDetails(): ViewModelHolder<SubscriptionDetailsViewModel> =
        ViewModelHolder(SubscriptionDetailsViewModel::class) {
            KoinPlatform.getKoin().get()
        }

    @Throws(Exception::class)
    fun createDonation(): ViewModelHolder<DonationViewModel> = ViewModelHolder(DonationViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    @Throws(Exception::class)
    fun createPixQr(): ViewModelHolder<PixQrViewModel> = ViewModelHolder(PixQrViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    @Throws(Exception::class)
    fun createAccountDetails(): ViewModelHolder<AccountDetailsViewModel> =
        ViewModelHolder(AccountDetailsViewModel::class) {
            KoinPlatform.getKoin().get()
        }

    @Throws(Exception::class)
    fun createRenameDevice(route: RenameDeviceNavRoute): ViewModelHolder<RenameDeviceViewModel> =
        ViewModelHolder(RenameDeviceViewModel::class) {
            KoinPlatform.getKoin().get { parametersOf(route) }
        }

    @Throws(Exception::class)
    fun createEditProfile(): ViewModelHolder<EditProfileViewModel> = ViewModelHolder(EditProfileViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    @Throws(Exception::class)
    fun createEditName(): ViewModelHolder<EditNameViewModel> = ViewModelHolder(EditNameViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    @Throws(Exception::class)
    fun createProfilePhoto(): ViewModelHolder<ProfilePhotoViewModel> = ViewModelHolder(ProfilePhotoViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    @Throws(Exception::class)
    fun createLogout(): ViewModelHolder<LogoutViewModel> = ViewModelHolder(LogoutViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    @Throws(Exception::class)
    fun createDeleteAccount(): ViewModelHolder<DeleteAccountViewModel> =
        ViewModelHolder(DeleteAccountViewModel::class) {
            KoinPlatform.getKoin().get()
        }

    @Throws(Exception::class)
    fun createDeleteAllProgress(): ViewModelHolder<DeleteAllProgressViewModel> =
        ViewModelHolder(DeleteAllProgressViewModel::class) {
            KoinPlatform.getKoin().get()
        }

    @Throws(Exception::class)
    fun createVerseSelection(): ViewModelHolder<VerseSelectionViewModel> =
        ViewModelHolder(VerseSelectionViewModel::class) {
            KoinPlatform.getKoin().get()
        }

    @Throws(Exception::class)
    fun createDeleteHighlightColor(
        route: DeleteHighlightColorNavRoute,
    ): ViewModelHolder<DeleteHighlightColorViewModel> = ViewModelHolder(DeleteHighlightColorViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route) }
    }

    @Throws(Exception::class)
    fun createDeleteNotes(route: DeleteNotesRoute): ViewModelHolder<DeleteNotesViewModel> =
        ViewModelHolder(DeleteNotesViewModel::class) {
            KoinPlatform.getKoin().get { parametersOf(route) }
        }

    @Throws(Exception::class)
    fun createDeleteVersion(route: DeleteVersionNavRoute): ViewModelHolder<DeleteVersionViewModel> =
        ViewModelHolder(DeleteVersionViewModel::class) {
            KoinPlatform.getKoin().get { parametersOf(route) }
        }

    @Throws(Exception::class)
    fun createShareVerse(route: ShareVerseNavRoute): ViewModelHolder<ShareVerseViewModel> =
        ViewModelHolder(ShareVerseViewModel::class) {
            KoinPlatform.getKoin().get { parametersOf(route) }
        }

    // Why: the image composer runs on its own ShareVerseViewModel, built from the passage as the Compose entry does.
    @Throws(Exception::class)
    fun createShareVerseImage(route: ShareVerseImageNavRoute): ViewModelHolder<ShareVerseViewModel> =
        ViewModelHolder(ShareVerseViewModel::class) {
            KoinPlatform.getKoin().get {
                parametersOf(
                    ShareVerseNavRoute(
                        bookId = route.bookId,
                        chapterNumber = route.chapterNumber,
                        verseNumbers = route.verseNumbers,
                    ),
                )
            }
        }

    @Throws(Exception::class)
    fun createCropPhoto(route: CropPhotoNavRoute): ViewModelHolder<CropPhotoViewModel> =
        ViewModelHolder(CropPhotoViewModel::class) {
            KoinPlatform.getKoin().get { parametersOf(route) }
        }

    @Throws(Exception::class)
    fun createReaderAppearance(): ViewModelHolder<ReaderAppearanceViewModel> =
        ViewModelHolder(ReaderAppearanceViewModel::class) {
            KoinPlatform.getKoin().get()
        }

    @Throws(Exception::class)
    fun createAnnotations(): ViewModelHolder<AnnotationsViewModel> = ViewModelHolder(AnnotationsViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    @Throws(Exception::class)
    fun createReleaseNotes(): ViewModelHolder<ReleaseNotesViewModel> = ViewModelHolder(ReleaseNotesViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    @Throws(Exception::class)
    fun createLogin(): ViewModelHolder<LoginViewModel> = ViewModelHolder(LoginViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    @Throws(Exception::class)
    fun createVerseNote(route: VerseNoteNavRoute): ViewModelHolder<VerseNoteViewModel> =
        ViewModelHolder(VerseNoteViewModel::class) {
            KoinPlatform.getKoin().get { parametersOf(route) }
        }

    @Throws(Exception::class)
    fun createLoginWarning(route: LoginWarningNavRoute): ViewModelHolder<LoginWarningViewModel> =
        ViewModelHolder(LoginWarningViewModel::class) {
            KoinPlatform.getKoin().get { parametersOf(route) }
        }

    @Throws(Exception::class)
    fun createLoginSyncNudge(): ViewModelHolder<LoginSyncNudgeViewModel> =
        ViewModelHolder(LoginSyncNudgeViewModel::class) {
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

    // Why: the banner the reader shows once its plan day is read, for that day.
    @Throws(Exception::class)
    fun createDayReadingCompleteBanner(day: PlanDayLocationModel): ViewModelHolder<DayReadingCompleteBannerViewModel> =
        ViewModelHolder(DayReadingCompleteBannerViewModel::class) {
            KoinPlatform.getKoin().get { parametersOf(day) }
        }

    @Throws(Exception::class)
    fun createInAppUpdate(route: InAppUpdateNavRoute): ViewModelHolder<InAppUpdateViewModel> =
        ViewModelHolder(InAppUpdateViewModel::class) {
            KoinPlatform.getKoin().get { parametersOf(route) }
        }

    @Throws(Exception::class)
    fun createNotificationPermission(): ViewModelHolder<NotificationPermissionViewModel> =
        ViewModelHolder(NotificationPermissionViewModel::class) {
            KoinPlatform.getKoin().get()
        }

    @Throws(Exception::class)
    fun createBibleVersion(): ViewModelHolder<BibleVersionViewModel> = ViewModelHolder(BibleVersionViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    @Throws(Exception::class)
    fun createPendingBibleUpdates(): ViewModelHolder<PendingBibleUpdatesViewModel> =
        ViewModelHolder(PendingBibleUpdatesViewModel::class) {
            KoinPlatform.getKoin().get()
        }

    @Throws(Exception::class)
    fun createEditPlanStartDate(): ViewModelHolder<EditPlanStartDateViewModel> =
        ViewModelHolder(EditPlanStartDateViewModel::class) {
            KoinPlatform.getKoin().get()
        }

    @Throws(Exception::class)
    fun createStudySuggestion(): ViewModelHolder<StudySuggestionViewModel> =
        ViewModelHolder(StudySuggestionViewModel::class) {
            KoinPlatform.getKoin().get()
        }

    @Throws(Exception::class)
    fun createChapterStudy(route: ChapterStudyNavRoute): ViewModelHolder<ChapterStudyViewModel> =
        ViewModelHolder(ChapterStudyViewModel::class) {
            KoinPlatform.getKoin().get { parametersOf(route) }
        }

    @Throws(Exception::class)
    fun createDayStudy(route: DayStudyNavRoute): ViewModelHolder<DayStudyRouteViewModel> =
        ViewModelHolder(DayStudyRouteViewModel::class) {
            KoinPlatform.getKoin().get { parametersOf(route) }
        }

    @Throws(Exception::class)
    fun createDayStudyCard(): ViewModelHolder<DayStudyViewModel> = ViewModelHolder(DayStudyViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    @Throws(Exception::class)
    fun createDayStudyBackgroundGeneration(): ViewModelHolder<DayStudyBackgroundGenerationViewModel> =
        ViewModelHolder(DayStudyBackgroundGenerationViewModel::class) {
            KoinPlatform.getKoin().get()
        }

    @Throws(Exception::class)
    fun createChat(route: ChatNavRoute): ViewModelHolder<ChatViewModel> = ViewModelHolder(ChatViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route) }
    }
}
