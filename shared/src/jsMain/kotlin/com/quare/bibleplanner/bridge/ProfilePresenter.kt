@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileOptionItemType
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiAction
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiEvent
import com.quare.bibleplanner.feature.profile.presentation.viewmodel.ProfileViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the sealed account status, a Loadable, a LocalDate or an enum, so the profile crosses as
 * plain values. A preference is null while it loads; the ones that can be empty once loaded (the Bible version, the
 * plan's start date) say so with their own loading flag. subscription is "loading", "free", "pro", or "none" where
 * the platform has no billing; theme and colorScheme are keys of the Theme and ProfileColorScheme entries ("dark",
 * "dynamic_colors"), language the locale tag ("pt-BR"), studySuggestion "disabled", "dialog" or "banner", and the dates
 * ISO dates ("2026-01-31").
 */
class JsProfileState internal constructor(
    val account: JsProfileAccount,
    val subscription: String,
    val isProCardVisible: Boolean,
    val shouldShowDonateOption: Boolean,
    val isInstagramLinkVisible: Boolean,
    val theme: String?,
    val colorScheme: String?,
    val language: String?,
    val isBibleVersionLoading: Boolean,
    val bibleVersionName: String?,
    val bibleDownloadProgress: Double?,
    val isPlanStartDateLoading: Boolean,
    val planStartDate: String?,
    val studySuggestion: String?,
    val annotations: JsAnnotationsSummary?,
    val currentDate: String,
    val appVersion: String,
    val isUpdateRowVisible: Boolean,
    val isCheckingForUpdate: Boolean,
    val isPrivacyOptionsVisible: Boolean,
)

/*
 * Why: status is "loading", "logged_out", "error" or "logged_in"; the other fields are the signed in user's, null for
 * the other statuses. photoUrl is the remote photo, null for a photo picked and not uploaded yet (the initials show).
 */
class JsProfileAccount internal constructor(
    val status: String,
    val displayName: String?,
    val email: String?,
    val photoUrl: String?,
)

class JsAnnotationsSummary internal constructor(
    val highlightCount: Int,
    val savedCount: Int,
    val noteCount: Int,
    val otherVersions: Array<JsOtherVersionCount>,
)

class JsOtherVersionCount internal constructor(
    val versionAbbreviation: String,
    val count: Int,
)

/*
 * Why: the JS analogue of NativeViewModels.createProfile(): React reaches the Profile tab's ViewModel through this
 * presenter, which maps its state to exported types and clears its ViewModelHolder on dispose(). The ViewModel
 * navigates through the shared back stack (the theme and language sheets, contact support, login, the paywall...),
 * which NavigationPresenter draws.
 */
class ProfilePresenter {
    private val holder = ViewModelHolder(ProfileViewModel::class) { KoinPlatform.getKoin().get() }

    fun observeState(onChange: (JsProfileState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    /*
     * Why: a snackbar of the shared screen, by key: "no_progress_to_delete", or a key per ProfileMessage
     * ("login_requires_internet", "logout_requires_internet"), which the web translates.
     */
    fun observeMessage(onMessage: (String) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            action.toMessageKey()?.let(onMessage)
        }
        return JsWatch(watch::cancel)
    }

    // Why: a legal page, Instagram or the store, which the ViewModel already guards against a double click.
    fun observeOpenLink(onOpenLink: (String) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            if (action is ProfileUiAction.OpenLink) onOpenLink(action.url)
        }
        return JsWatch(watch::cancel)
    }

    // Why: type is a ProfileOptionItemType name ("THEME", "CONTACT_SUPPORT"); one the ViewModel doesn't have is ignored.
    fun handleItemClick(type: String) {
        val itemType = ProfileOptionItemType.entries.find { it.name == type } ?: return
        send(ProfileUiEvent.OnItemClick(itemType))
    }

    fun handleProCardClick() {
        send(ProfileUiEvent.OnProCardClick)
    }

    fun handleAccountCardClick() {
        send(ProfileUiEvent.OnAccountCardClick)
    }

    fun handleEditProfileClick() {
        send(ProfileUiEvent.OnEditProfileClick)
    }

    fun handleAvatarClick() {
        send(ProfileUiEvent.OnAvatarClick)
    }

    fun handleLoginClick() {
        send(ProfileUiEvent.OnLoginClick)
    }

    fun handleLogoutClick() {
        send(ProfileUiEvent.OnLogoutClick)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: ProfileUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
