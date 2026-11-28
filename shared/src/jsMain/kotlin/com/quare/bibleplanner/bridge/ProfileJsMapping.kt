package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionMode
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionSettingsModel
import com.quare.bibleplanner.core.profile.domain.model.AvatarSource
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import com.quare.bibleplanner.feature.profile.domain.model.AccountStatusModel
import com.quare.bibleplanner.feature.profile.presentation.model.AnnotationsSummaryModel
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileColorScheme
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileMessage
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiAction
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiState
import software.quare.loadable.Loadable
import software.quare.loadable.loadedOrNull
import software.quare.loadable.valueOrNull

/*
 * Why: the mapping of ProfilePresenter lives in a file that isn't @JsExport, so its helpers stay out of the library's
 * exports (and their names can't clash there).
 */
internal fun ProfileUiState.toJs(): JsProfileState = JsProfileState(
    account = accountStatusModel.toJs(),
    subscription = subscriptionStatus.toSubscriptionKey(),
    isProCardVisible = isProCardVisible.valueOrNull() == true,
    shouldShowDonateOption = shouldShowDonateOption.valueOrNull() == true,
    isInstagramLinkVisible = isInstagramLinkVisible.valueOrNull() == true,
    theme = theme.valueOrNull()?.toKey(),
    colorScheme = colorScheme.valueOrNull()?.toKey(),
    language = selectedLanguage.valueOrNull()?.toLocaleTag(),
    isBibleVersionLoading = bibleVersionName is Loadable.Loading,
    bibleVersionName = bibleVersionName.valueOrNull(),
    bibleDownloadProgress = bibleDownloadProgress.valueOrNull()?.toDouble(),
    isPlanStartDateLoading = planStartDate is Loadable.Loading,
    planStartDate = planStartDate.valueOrNull()?.toString(),
    studySuggestion = studySuggestion.valueOrNull()?.toKey(),
    annotations = annotationsSummary.valueOrNull()?.toJs(),
    currentDate = currentDate.toString(),
    appVersion = appVersion,
    isUpdateRowVisible = isUpdateRowVisible,
    isCheckingForUpdate = isCheckingForUpdate,
    isPrivacyOptionsVisible = isPrivacyOptionsVisible,
)

// Why: the Copy action has no sender in the ViewModel today, so the web leaves it out with the links.
internal fun ProfileUiAction.toMessageKey(): String? = when (this) {
    ProfileUiAction.ShowNoProgressToDelete -> "no_progress_to_delete"
    is ProfileUiAction.ShowSnackbar -> message.toKey()
    is ProfileUiAction.OpenLink, is ProfileUiAction.Copy -> null
}

/*
 * Why: the subscription's key, shared with the contact support sheet: a loaded null means the platform has no billing,
 * which the screens tell apart from a free user.
 */
internal fun Loadable<SubscriptionStatus?>.toSubscriptionKey(): String {
    val loaded = loadedOrNull() ?: return "loading"
    return when (loaded.value) {
        null -> "none"
        SubscriptionStatus.Free -> "free"
        is SubscriptionStatus.Pro -> "pro"
    }
}

private fun AccountStatusModel.toJs(): JsProfileAccount = when (this) {
    AccountStatusModel.Loading -> createAccountWithoutUser("loading")

    AccountStatusModel.LoggedOut -> createAccountWithoutUser("logged_out")

    AccountStatusModel.Error -> createAccountWithoutUser("error")

    is AccountStatusModel.LoggedIn -> JsProfileAccount(
        status = "logged_in",
        displayName = profile.displayName,
        email = profile.email,
        photoUrl = (profile.avatar as? AvatarSource.Remote)?.url,
    )
}

private fun createAccountWithoutUser(status: String): JsProfileAccount = JsProfileAccount(
    status = status,
    displayName = null,
    email = null,
    photoUrl = null,
)

private fun StudySuggestionSettingsModel.toKey(): String = if (isEnabled) {
    when (mode) {
        StudySuggestionMode.DIALOG -> "dialog"
        StudySuggestionMode.BANNER -> "banner"
    }
} else {
    "disabled"
}

// Why: the keys the web translates, spelled out so renaming an entry can't change them.
private fun ProfileColorScheme.toKey(): String = when (this) {
    ProfileColorScheme.DYNAMIC_COLORS -> "dynamic_colors"
    ProfileColorScheme.STANDARD_CONTRAST -> "standard_contrast"
    ProfileColorScheme.MEDIUM_CONTRAST -> "medium_contrast"
    ProfileColorScheme.HIGH_CONTRAST -> "high_contrast"
}

private fun ProfileMessage.toKey(): String = when (this) {
    ProfileMessage.DELETE_ACCOUNT_REQUIRES_INTERNET -> "delete_account_requires_internet"
    ProfileMessage.LOGIN_REQUIRES_INTERNET -> "login_requires_internet"
    ProfileMessage.LOGOUT_REQUIRES_INTERNET -> "logout_requires_internet"
    ProfileMessage.UP_TO_DATE -> "up_to_date"
    ProfileMessage.UPDATE_CHECK_FAILED -> "update_check_failed"
}

private fun AnnotationsSummaryModel.toJs(): JsAnnotationsSummary = JsAnnotationsSummary(
    highlightCount = highlightCount,
    savedCount = savedCount,
    noteCount = noteCount,
    otherVersions = otherVersions
        .map { version ->
            JsOtherVersionCount(
                versionAbbreviation = version.versionAbbreviation,
                count = version.count,
            )
        }.toTypedArray(),
)
