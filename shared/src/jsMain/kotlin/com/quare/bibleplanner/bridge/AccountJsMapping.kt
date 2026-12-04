package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.profile.domain.model.AvatarSource
import com.quare.bibleplanner.feature.deleteaccount.presentation.model.DeleteAccountUiAction
import com.quare.bibleplanner.feature.deleteaccount.presentation.model.DeleteAccountUiState
import com.quare.bibleplanner.feature.deleteaccount.presentation.model.DeleteAccountUiStatus
import com.quare.bibleplanner.feature.deleteprogress.presentation.model.DeleteAllProgressUiState
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditNameUiState
import com.quare.bibleplanner.feature.editprofile.presentation.model.ProfilePhotoUiState
import com.quare.bibleplanner.feature.logout.presentation.model.LogoutUiAction
import com.quare.bibleplanner.feature.logout.presentation.model.LogoutUiState
import software.quare.loadable.loadedOrNull

/*
 * Why: the mapping of the account presenters (EditNamePresenter, ProfilePhotoPresenter, LogoutPresenter,
 * DeleteAccountPresenter, DeleteAllProgressPresenter) lives in a file that isn't @JsExport, so its helpers stay out of
 * the library's exports (and their names can't clash there).
 */
internal fun EditNameUiState.toJs(): JsEditNameState {
    val loaded = currentName.loadedOrNull()
    return JsEditNameState(
        isLoading = loaded == null,
        currentName = loaded?.value,
    )
}

internal fun ProfilePhotoUiState.toJs(): JsProfilePhotoState {
    val loaded = profile.loadedOrNull()
    val user = loaded?.value
    return JsProfilePhotoState(
        isLoading = loaded == null,
        displayName = user?.displayName,
        photoUrl = (user?.avatar as? AvatarSource.Remote)?.url,
        canUseProviderPhoto = user != null && user.hasProviderPhoto && !user.isUsingProviderPhoto,
        canRemovePhoto = user?.hasVisiblePhoto == true,
    )
}

internal fun LogoutUiState.toJs(): JsLogoutState = when (this) {
    LogoutUiState.Idle -> JsLogoutState(
        status = "idle",
        phase = null,
    )

    is LogoutUiState.Loading -> JsLogoutState(
        status = "loading",
        phase = phase.name.lowercase(),
    )

    LogoutUiState.PendingChangesError -> JsLogoutState(
        status = "pending_changes_error",
        phase = null,
    )
}

internal fun DeleteAccountUiState.toJs(): JsDeleteAccountState = JsDeleteAccountState(
    status = when (status) {
        DeleteAccountUiStatus.Idle -> "idle"
        is DeleteAccountUiStatus.Deleting -> "deleting"
        DeleteAccountUiStatus.Deleted -> "deleted"
    },
    phase = (status as? DeleteAccountUiStatus.Deleting)?.phase?.name?.lowercase(),
    confirmationText = confirmationText,
    isConfirmEnabled = isConfirmEnabled,
    subscriptionStore = subscriptionStore?.name?.lowercase(),
    confirmationKeyword = confirmationKeyword,
)

internal fun DeleteAllProgressUiState.toStatusKey(): String = when (this) {
    is DeleteAllProgressUiState.Idle -> "idle"
    DeleteAllProgressUiState.Loading -> "loading"
    DeleteAllProgressUiState.Success -> "success"
}

// Why: the sign out's outcome as the web's key: "success" as the dialog closes, "error" while it stays open.
internal fun LogoutUiAction.toOutcomeKey(): String = when (this) {
    LogoutUiAction.NotifySuccess -> "success"
    is LogoutUiAction.ShowError -> "error"
}

// Why: the delete account's outcome, with the same keys as the sign out's.
internal fun DeleteAccountUiAction.toOutcomeKey(): String = when (this) {
    DeleteAccountUiAction.NotifySuccess -> "success"
    DeleteAccountUiAction.ShowError -> "error"
}

// Why: React stops observing through a JsWatch, since the common Watch can't be exported.
internal fun <T : Any> FlowWatcher<T>.observeJs(onEach: (T) -> Unit): JsWatch = JsWatch(observe(onEach)::cancel)
