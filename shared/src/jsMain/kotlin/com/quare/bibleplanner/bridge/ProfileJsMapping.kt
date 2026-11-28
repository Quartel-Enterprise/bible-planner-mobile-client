package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionSettingsModel
import com.quare.bibleplanner.core.profile.domain.model.AvatarSource
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.feature.profile.domain.model.AccountStatusModel
import com.quare.bibleplanner.feature.profile.presentation.model.AnnotationsSummaryModel
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiAction
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiState
import software.quare.loadable.Loadable
import software.quare.loadable.loadedOrNull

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
    colorScheme = colorScheme.valueOrNull()?.name?.lowercase(),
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
    is ProfileUiAction.ShowSnackbar -> message.name.lowercase()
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

internal fun <T> Loadable<T>.valueOrNull(): T? = loadedOrNull()?.value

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

private fun StudySuggestionSettingsModel.toKey(): String = if (isEnabled) mode.name.lowercase() else "disabled"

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
