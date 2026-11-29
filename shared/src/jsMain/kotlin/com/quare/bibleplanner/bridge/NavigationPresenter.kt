@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DeleteNotesRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserNavRoute
import com.quare.bibleplanner.core.model.route.PendingBibleUpdatesNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackDestination
import com.quare.bibleplanner.feature.bibleversion.domain.usecase.ShouldShowBibleUpdatePromptUseCase
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the sealed NavKey, so each back stack entry crosses as plain values. id tells entries
 * apart (stable while the route stays on the stack), and kind is "main", "day", "delete_notes", "theme",
 * "app_language", "contact_support", "read", "release_notes", "bible_version", "edit_plan_start_date",
 * "study_suggestion", "reader_appearance", "annotations", "chapter_study", "day_study", "book_details",
 * "day_reading_complete", "pending_bible_updates", "delete_version", "donation", "pix_qr", "verse_selection",
 * "verse_note", "delete_highlight_color", "add_notes_free_warning", "chat", "login", "login_warning",
 * "login_sync_nudge", "paywall", "paywall_teaser", "congrats", "subscription_details", "account_details",
 * "rename_device", "edit_profile", "edit_name", "edit_photo_source", "expanded_photo", "crop_photo", "logout",
 * "delete_account", "delete_all_progress", "share_verse", "share_verse_image", or "unsupported" for a route the web
 * doesn't draw yet. The route's arguments come in the field named after its kind, null for the other kinds.
 */
class JsRoute internal constructor(
    val id: String,
    val kind: String,
    val day: JsDayRoute?,
    val deleteNotes: JsDeleteNotesRoute?,
    val read: JsReadRoute?,
    val verseNote: JsVerseNoteRoute?,
    val deleteHighlightColor: JsDeleteHighlightColorRoute?,
    val addNotesFreeWarning: JsAddNotesFreeWarningRoute?,
    val bookDetails: JsBookDetailsRoute?,
    val dayReadingComplete: JsDayReadingCompleteRoute?,
    val deleteVersion: JsDeleteVersionRoute?,
    val chapterStudy: JsChapterStudyRoute?,
    val dayStudy: JsDayStudyRoute?,
    val chat: JsChatRoute?,
    val loginWarning: JsLoginWarningRoute?,
    val paywall: JsPaywallRoute?,
    val paywallTeaser: JsPaywallTeaserRoute?,
    val renameDevice: JsRenameDeviceRoute?,
    val shareVerse: JsShareVerseRoute?,
    val shareVerseImage: JsShareVerseRoute?,
    val cropPhoto: JsCropPhotoRoute?,
)

/*
 * Why: the day's arguments, readingPlanType being the ReadingPlanType name ("CHRONOLOGICAL"). The presenter of the
 * screen takes this object back, so TypeScript never builds a route the ViewModel would fail to read.
 */
class JsDayRoute internal constructor(
    internal val route: DayNavRoute,
) {
    val weekNumber: Int get() = route.weekNumber
    val dayNumber: Int get() = route.dayNumber
    val readingPlanType: String get() = route.readingPlanType
}

class JsDeleteNotesRoute internal constructor(
    internal val route: DeleteNotesRoute,
) {
    val weekNumber: Int get() = route.week
    val dayNumber: Int get() = route.day
}

// Why: the presenters of these routes take them back; their arguments only pick what the ViewModel shows.
class JsLoginWarningRoute internal constructor(
    internal val route: LoginWarningNavRoute,
)

class JsPaywallRoute internal constructor(
    internal val route: PaywallNavRoute,
)

class JsPaywallTeaserRoute internal constructor(
    internal val route: PaywallTeaserNavRoute,
)

/*
 * Why: the web's host of the shared back stack, the JS analogue of RootAppNavDisplay: it has AppBackStack follow the
 * Navigator's commands, so the presenters' ViewModels navigate as they do on the other platforms, and reports the
 * entries for React to draw. Only one host per page follows the commands, so React keeps exactly one of these, and
 * dispose() stops following them. The web never reports a wide layout, so the study opens as a screen of its own. It
 * also opens the pending Bible updates prompt when there are new revisions to offer, as the Compose root does.
 */
class NavigationPresenter {
    private val koin = KoinPlatform.getKoin()
    private val backStack = koin.get<AppBackStack>()
    private val scope = MainScope()

    init {
        // Why: a page coming back from a web sign-in starts where the login sheet left it, before any command lands.
        backStack.restore(SignInReturnStack.take())
        val navigator = koin.get<Navigator>()
        val trackDestination = koin.get<TrackDestination>()
        scope.launch { backStack.follow(navigator.commands) }
        scope.launch {
            backStack.entries
                .map { entries -> entries.last() }
                .distinctUntilChanged()
                .collect(trackDestination::invoke)
        }
        promptPendingBibleUpdates(navigator)
    }

    // Why: what PendingBibleUpdatesPromptOverlay does in the Compose root, once per page.
    private fun promptPendingBibleUpdates(navigator: Navigator) {
        val shouldShowBibleUpdatePrompt = koin.get<ShouldShowBibleUpdatePromptUseCase>()
        scope.launch {
            if (shouldShowBibleUpdatePrompt()) navigator.navigate(PendingBibleUpdatesNavRoute)
        }
    }

    fun observeStack(onChange: (Array<JsRoute>) -> Unit): JsWatch {
        val watcher = FlowWatcher(
            flow = backStack.entries,
            scope = scope,
        )
        val mapper = JsRouteMapper()
        val watch = watcher.observe { entries ->
            onChange(mapper.map(entries))
        }
        return JsWatch(watch::cancel)
    }

    /*
     * Why: the browser's back and forward buttons and the placeholder's back button move the stack directly, as
     * Compose's NavDisplay does. Each returns the stack's new size, so the browser history learns at once whether the
     * stack could follow (there may be nothing left to go forward to).
     */
    fun navigateBack(): Int {
        backStack.navigateBack()
        return backStack.entries.value.size
    }

    fun navigateForward(): Int {
        backStack.navigateForward()
        return backStack.entries.value.size
    }

    fun dispose() {
        scope.cancel()
    }
}
