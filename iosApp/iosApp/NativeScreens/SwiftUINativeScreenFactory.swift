import Shared

/// Builds the screens Kotlin draws in SwiftUI; each one owns its ViewModel through a `ViewModelHolder`.
final class SwiftUINativeScreenFactory: NativeScreenFactory {
    func createReadingPlanScreen() -> any NativeScreen {
        ReadingPlanScreens.readingPlan()
    }

    func createBooksScreen() -> any NativeScreen {
        BooksScreens.books()
    }

    func createDayScreen(route: DayNavRoute, isWide: Bool) -> any NativeWideLayoutScreen {
        SwiftUIDayScreen(route: route, isWide: isWide)
    }

    func createReadScreen(route: ReadNavRoute, host: NativeReadHost) -> any NativeWideLayoutScreen {
        SwiftUIReadScreen(route: route, host: host)
    }

    func createListeningPlayerScreen() -> any NativeListeningPlayerScreen {
        SwiftUIListeningPlayerScreen()
    }

    func createProfileScreen() -> any NativeScreen {
        ProfileScreens.profile()
    }

    func createThemeSelectionScreen() -> any NativeSheetScreen {
        ProfileScreens.themeSelection()
    }

    func createAppLanguageScreen() -> any NativeSheetScreen {
        ProfileScreens.appLanguage()
    }

    func createContactSupportScreen() -> any NativeSheetScreen {
        ProfileScreens.contactSupport()
    }

    func createLoginScreen(route: LoginNavRoute) -> any NativeLoginScreen {
        LoginScreens.login(route: route)
    }

    func createLoginWarningScreen(route: LoginWarningNavRoute) -> any NativeSheetScreen {
        LoginScreens.loginWarning(route: route)
    }

    func createLoginSyncNudgeScreen() -> any NativeSheetScreen {
        LoginScreens.loginSyncNudge()
    }

    func createNotificationPermissionScreen() -> any NativeSheetScreen {
        NotificationPermissionScreens.notificationPermission()
    }

    func createBibleVersionScreen() -> any NativeSheetScreen {
        BibleVersionScreens.bibleVersion()
    }

    func createPendingBibleUpdatesScreen() -> any NativeSheetScreen {
        BibleVersionScreens.pendingUpdates()
    }

    func createEditPlanStartDateScreen() -> any NativeSheetScreen {
        PlanStartDateScreens.planStartDate()
    }

    func createStudySuggestionScreen() -> any NativeSheetScreen {
        StudySuggestionScreens.studySuggestion()
    }

    func createPaywallScreen(route: PaywallNavRoute) -> any NativeScreen {
        ProScreens.paywall(route: route)
    }

    func createPaywallTeaserScreen(route: PaywallTeaserNavRoute) -> any NativeSheetScreen {
        ProScreens.paywallTeaser(route: route)
    }

    func createStudyUnlockScreen(route: StudyUnlockNavRoute) -> any NativeSheetScreen {
        ProScreens.studyUnlock(route: route)
    }

    func createAddNotesFreeWarningScreen(route: AddNotesFreeWarningNavRoute) -> any NativeSheetScreen {
        ProScreens.addNotesFreeWarning(route: route)
    }

    func createCongratsScreen() -> any NativeSheetScreen {
        ProScreens.congrats()
    }

    func createSubscriptionDetailsScreen() -> any NativeSheetScreen {
        ProScreens.subscriptionDetails()
    }

    func createDonationScreen() -> any NativeSheetScreen {
        DonationScreens.donation()
    }

    func createPixQrScreen() -> any NativeSheetScreen {
        DonationScreens.pixQr()
    }

    func createAccountDetailsScreen() -> any NativeSheetScreen {
        AccountScreens.accountDetails()
    }

    func createRenameDeviceScreen(route: RenameDeviceNavRoute) -> any NativeSheetScreen {
        AccountScreens.renameDevice(route: route)
    }

    func createEditProfileScreen() -> any NativeSheetScreen {
        AccountScreens.editProfile()
    }

    func createEditNameScreen() -> any NativeSheetScreen {
        AccountScreens.editName()
    }

    func createEditPhotoSourceScreen() -> any NativeSheetScreen {
        AccountScreens.editPhotoSource()
    }

    func createLogoutScreen() -> any NativeSheetScreen {
        AccountScreens.logout()
    }

    func createDeleteAccountScreen() -> any NativeSheetScreen {
        AccountScreens.deleteAccount()
    }

    func createDeleteProgressScreen() -> any NativeSheetScreen {
        AccountScreens.deleteProgress()
    }

    func createVerseSelectionScreen(host: NativeVerseSelectionHost) -> any NativeVerseSelectionScreen {
        VerseScreens.selection(host: host)
    }

    func createDeleteHighlightColorScreen(route: DeleteHighlightColorNavRoute) -> any NativeSheetScreen {
        VerseScreens.deleteHighlightColor(route: route)
    }

    func createDeleteNotesScreen(route: DeleteNotesRoute) -> any NativeSheetScreen {
        DayDialogScreens.deleteNotes(route: route)
    }

    func createDeleteVersionScreen(route: DeleteVersionNavRoute) -> any NativeSheetScreen {
        BibleVersionScreens.deleteVersion(route: route)
    }

    func createShareVerseScreen(route: ShareVerseNavRoute) -> any NativeSheetScreen {
        VerseScreens.shareVerse(route: route)
    }

    func createShareVerseImageScreen(route: ShareVerseImageNavRoute) -> any NativeSheetScreen {
        VerseScreens.shareVerseImage(route: route)
    }

    func createCropPhotoScreen(route: CropPhotoNavRoute) -> any NativeScreen {
        AccountScreens.cropPhoto(route: route)
    }

    func createExpandedPhotoScreen() -> any NativeSheetScreen {
        AccountScreens.expandedPhoto()
    }

    func createReaderAppearanceScreen() -> any NativeReaderAppearanceScreen {
        SwiftUIReaderAppearanceScreen()
    }

    func createBookDetailsScreen(route: BookDetailsNavRoute) -> any NativeScreen {
        SwiftUIBookDetailsScreen(route: route)
    }

    func createDayReadingCompleteScreen(route: DayReadingCompleteNavRoute) -> any NativeSheetScreen {
        DayReadingCompleteScreens.dayReadingComplete(route: route)
    }

    func createInAppUpdateScreen(route: InAppUpdateNavRoute) -> any NativeSheetScreen {
        InAppUpdateScreens.inAppUpdate(route: route)
    }

    func createAnnotationsScreen() -> any NativeScreen {
        SwiftUIAnnotationsScreen()
    }

    func createReleaseNotesScreen() -> any NativeScreen {
        SwiftUIReleaseNotesScreen()
    }

    func createVerseNoteScreen(route: VerseNoteNavRoute) -> any NativeSheetScreen {
        VerseNoteScreens.verseNote(route: route)
    }

    func createChapterStudyScreen(route: ChapterStudyNavRoute, isWide: Bool) -> any NativeWideLayoutScreen {
        StudyScreens.chapterStudy(route: route, isWide: isWide)
    }

    func createDayStudyScreen(route: DayStudyNavRoute, isWide: Bool) -> any NativeWideLayoutScreen {
        StudyScreens.dayStudy(route: route, isWide: isWide)
    }

    func createDayStudyBackgroundGenerationScreen(host: NativeOverlayCardHost) -> any NativeScreen {
        SwiftUIDayStudyBackgroundGenerationScreen(host: host)
    }

    func createChatScreen(route: ChatNavRoute, host: NativeBottomOverlayHost) -> any NativeScreen {
        SwiftUIChatScreen(route: route, host: host)
    }
}
