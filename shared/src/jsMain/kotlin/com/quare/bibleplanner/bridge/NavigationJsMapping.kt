package com.quare.bibleplanner.bridge

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.AccountDetailsNavRoute
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.AnnotationsNavRoute
import com.quare.bibleplanner.core.model.route.AppLanguageNavRoute
import com.quare.bibleplanner.core.model.route.BibleVersionSelectorRoute
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.ChatNavRoute
import com.quare.bibleplanner.core.model.route.CongratsNavRoute
import com.quare.bibleplanner.core.model.route.ContactSupportNavRoute
import com.quare.bibleplanner.core.model.route.CropPhotoNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.model.route.DayStudyNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAccountNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAllProgressNavRoute
import com.quare.bibleplanner.core.model.route.DeleteHighlightColorNavRoute
import com.quare.bibleplanner.core.model.route.DeleteNotesRoute
import com.quare.bibleplanner.core.model.route.DeleteVersionNavRoute
import com.quare.bibleplanner.core.model.route.DonationNavRoute
import com.quare.bibleplanner.core.model.route.EditNameNavRoute
import com.quare.bibleplanner.core.model.route.EditPhotoSourceNavRoute
import com.quare.bibleplanner.core.model.route.EditPlanStartDateNavRoute
import com.quare.bibleplanner.core.model.route.EditProfileNavRoute
import com.quare.bibleplanner.core.model.route.ExpandedPhotoNavRoute
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.model.route.LoginSyncNudgeNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.LogoutNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserNavRoute
import com.quare.bibleplanner.core.model.route.PendingBibleUpdatesNavRoute
import com.quare.bibleplanner.core.model.route.PixQrNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.ReaderAppearanceNavRoute
import com.quare.bibleplanner.core.model.route.ReleaseNotesNavRoute
import com.quare.bibleplanner.core.model.route.RenameDeviceNavRoute
import com.quare.bibleplanner.core.model.route.ShareVerseImageNavRoute
import com.quare.bibleplanner.core.model.route.ShareVerseNavRoute
import com.quare.bibleplanner.core.model.route.StudySuggestionNavRoute
import com.quare.bibleplanner.core.model.route.SubscriptionDetailsNavRoute
import com.quare.bibleplanner.core.model.route.ThemeNavRoute
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute
import com.quare.bibleplanner.core.model.route.VerseSelectionNavRoute

/*
 * Why: a JsRoute's id tells React's entries apart, so it can't come from toString(): a plain object route
 * (PixQrNavRoute) prints as "[object Object]" on JS. Each route gets a number the first time it is on the stack, found
 * again by equality (a data class by its arguments, an object by identity), and keeps it while it stays there.
 * Kept out of the @JsExport file, so the mapping stays out of the library's exports.
 */
internal class JsRouteMapper {
    private val ids = mutableMapOf<NavKey, String>()
    private var nextId = 0

    fun map(entries: List<NavKey>): Array<JsRoute> {
        ids.keys.retainAll(entries.toSet())
        return entries.map { route -> route.toJsRoute(id = ids.getOrPut(route) { "route-${nextId++}" }) }.toTypedArray()
    }
}

private fun NavKey.toJsRoute(id: String): JsRoute = JsRoute(
    id = id,
    kind = when (this) {
        MainNavRoute -> "main"
        is DayNavRoute -> "day"
        is DeleteNotesRoute -> "delete_notes"
        is ReadNavRoute -> "read"
        ThemeNavRoute -> "theme"
        AppLanguageNavRoute -> "app_language"
        ContactSupportNavRoute -> "contact_support"
        ReleaseNotesNavRoute -> "release_notes"
        BibleVersionSelectorRoute -> "bible_version"
        EditPlanStartDateNavRoute -> "edit_plan_start_date"
        StudySuggestionNavRoute -> "study_suggestion"
        ReaderAppearanceNavRoute -> "reader_appearance"
        AnnotationsNavRoute -> "annotations"
        VerseSelectionNavRoute -> "verse_selection"
        is VerseNoteNavRoute -> "verse_note"
        is DeleteHighlightColorNavRoute -> "delete_highlight_color"
        is AddNotesFreeWarningNavRoute -> "add_notes_free_warning"
        is BookDetailsNavRoute -> "book_details"
        is DayReadingCompleteNavRoute -> "day_reading_complete"
        PendingBibleUpdatesNavRoute -> "pending_bible_updates"
        is DeleteVersionNavRoute -> "delete_version"
        DonationNavRoute -> "donation"
        PixQrNavRoute -> "pix_qr"
        is ChapterStudyNavRoute -> "chapter_study"
        is DayStudyNavRoute -> "day_study"
        is ChatNavRoute -> "chat"
        is LoginNavRoute -> "login"
        is LoginWarningNavRoute -> "login_warning"
        LoginSyncNudgeNavRoute -> "login_sync_nudge"
        is PaywallNavRoute -> "paywall"
        is PaywallTeaserNavRoute -> "paywall_teaser"
        CongratsNavRoute -> "congrats"
        SubscriptionDetailsNavRoute -> "subscription_details"
        AccountDetailsNavRoute -> "account_details"
        is RenameDeviceNavRoute -> "rename_device"
        EditProfileNavRoute -> "edit_profile"
        EditNameNavRoute -> "edit_name"
        EditPhotoSourceNavRoute -> "edit_photo_source"
        ExpandedPhotoNavRoute -> "expanded_photo"
        is CropPhotoNavRoute -> "crop_photo"
        LogoutNavRoute -> "logout"
        DeleteAccountNavRoute -> "delete_account"
        DeleteAllProgressNavRoute -> "delete_all_progress"
        is ShareVerseNavRoute -> "share_verse"
        is ShareVerseImageNavRoute -> "share_verse_image"
        else -> "unsupported"
    },
    day = (this as? DayNavRoute)?.let(::JsDayRoute),
    deleteNotes = (this as? DeleteNotesRoute)?.let(::JsDeleteNotesRoute),
    read = (this as? ReadNavRoute)?.let(::JsReadRoute),
    verseNote = (this as? VerseNoteNavRoute)?.let(::JsVerseNoteRoute),
    deleteHighlightColor = (this as? DeleteHighlightColorNavRoute)?.let(::JsDeleteHighlightColorRoute),
    addNotesFreeWarning = (this as? AddNotesFreeWarningNavRoute)?.let(::JsAddNotesFreeWarningRoute),
    bookDetails = (this as? BookDetailsNavRoute)?.let(::JsBookDetailsRoute),
    dayReadingComplete = (this as? DayReadingCompleteNavRoute)?.let(::JsDayReadingCompleteRoute),
    deleteVersion = (this as? DeleteVersionNavRoute)?.let(::JsDeleteVersionRoute),
    chapterStudy = (this as? ChapterStudyNavRoute)?.let(::JsChapterStudyRoute),
    dayStudy = (this as? DayStudyNavRoute)?.let(::JsDayStudyRoute),
    chat = (this as? ChatNavRoute)?.let(::JsChatRoute),
    loginWarning = (this as? LoginWarningNavRoute)?.let(::JsLoginWarningRoute),
    paywall = (this as? PaywallNavRoute)?.let(::JsPaywallRoute),
    paywallTeaser = (this as? PaywallTeaserNavRoute)?.let(::JsPaywallTeaserRoute),
    renameDevice = (this as? RenameDeviceNavRoute)?.let(::JsRenameDeviceRoute),
    shareVerse = (this as? ShareVerseNavRoute)?.let(::JsShareVerseRoute),
    shareVerseImage = (this as? ShareVerseImageNavRoute)?.toShareVerseRoute()?.let(::JsShareVerseRoute),
    cropPhoto = (this as? CropPhotoNavRoute)?.let(::JsCropPhotoRoute),
)

// Why: the image composer builds its ShareVerseViewModel from the share route's arguments, as its Compose entry does.
private fun ShareVerseImageNavRoute.toShareVerseRoute(): ShareVerseNavRoute = ShareVerseNavRoute(
    bookId = bookId,
    chapterNumber = chapterNumber,
    verseNumbers = verseNumbers,
)
