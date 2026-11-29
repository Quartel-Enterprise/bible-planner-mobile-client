package com.quare.bibleplanner.feature.editprofile.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.image.MAX_AVATAR_SOURCE_BYTES
import com.quare.bibleplanner.core.model.route.CropPhotoNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.profile.domain.usecase.ObserveUserProfile
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.editprofile.domain.usecase.RemoveProfilePhoto
import com.quare.bibleplanner.feature.editprofile.domain.usecase.UseProviderPhoto
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditProfileMessage
import com.quare.bibleplanner.feature.editprofile.presentation.model.ProfilePhotoUiAction
import com.quare.bibleplanner.feature.editprofile.presentation.model.ProfilePhotoUiEvent
import com.quare.bibleplanner.feature.editprofile.presentation.model.ProfilePhotoUiState
import com.quare.bibleplanner.ui.utils.presentation.TrackedViewModel
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.size
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import software.quare.loadable.Loadable
import software.quare.loadable.toLoaded

class ProfilePhotoViewModel internal constructor(
    private val removeProfilePhoto: RemoveProfilePhoto,
    private val useProviderPhoto: UseProviderPhoto,
    observeUserProfile: ObserveUserProfile,
    platform: Platform,
    trackEvent: TrackEvent,
) : TrackedViewModel<ProfilePhotoUiEvent>(trackEvent) {
    val uiAction: SharedFlow<ProfilePhotoUiAction>
        field = MutableSharedFlow<ProfilePhotoUiAction>()

    // Why: neither the desktop app nor the browser has the camera picker the other UIs open.
    private val isCameraAvailable: Boolean = platform !is Platform.Desktop && platform !is Platform.Web

    val uiState: StateFlow<ProfilePhotoUiState> = observeUserProfile()
        .map { profile ->
            ProfilePhotoUiState(
                profile = profile.toLoaded(),
                isCameraAvailable = isCameraAvailable,
            )
        }.onStart { emit(createInitialState()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = createInitialState(),
        )

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<ProfilePhotoUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<ProfilePhotoUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    override fun handleEvent(event: ProfilePhotoUiEvent) {
        when (event) {
            ProfilePhotoUiEvent.OnUseProviderPhotoClick -> fallBackToProviderPhoto()
            ProfilePhotoUiEvent.OnRemovePhotoClick -> removePhoto()
            ProfilePhotoUiEvent.OnPickFromGalleryClick -> emit(ProfilePhotoUiAction.LaunchGalleryPicker)
            ProfilePhotoUiEvent.OnTakePhotoClick -> emit(ProfilePhotoUiAction.LaunchCameraPicker)
            is ProfilePhotoUiEvent.OnImagePicked -> onImagePicked(event.file)
        }
    }

    private fun onImagePicked(file: PlatformFile?) {
        if (file == null) return
        viewModelScope.launch {
            val size = suspendRunCatching { file.size() }.getOrElse {
                showSnackbar(EditProfileMessage.PHOTO_UNREADABLE)
                return@launch
            }
            if (size > MAX_AVATAR_SOURCE_BYTES) {
                showSnackbar(EditProfileMessage.PHOTO_TOO_LARGE)
                return@launch
            }
            uiAction.emit(ProfilePhotoUiAction.OpenCrop(CropPhotoNavRoute(file)))
        }
    }

    private fun fallBackToProviderPhoto() {
        viewModelScope.launch {
            useProviderPhoto()
            finishWith(EditProfileMessage.PHOTO_SYNCED)
        }
    }

    private fun removePhoto() {
        viewModelScope.launch {
            removeProfilePhoto()
            finishWith(EditProfileMessage.PHOTO_REMOVED)
        }
    }

    private suspend fun finishWith(message: EditProfileMessage) {
        uiAction.emit(ProfilePhotoUiAction.PhotoChanged)
        uiAction.emit(ProfilePhotoUiAction.ShowSnackbar(message))
    }

    private suspend fun showSnackbar(message: EditProfileMessage) {
        uiAction.emit(ProfilePhotoUiAction.ShowSnackbar(message))
    }

    private fun emit(action: ProfilePhotoUiAction) {
        viewModelScope.launch { uiAction.emit(action) }
    }

    private fun createInitialState(): ProfilePhotoUiState = ProfilePhotoUiState(
        profile = Loadable.Loading,
        isCameraAvailable = isCameraAvailable,
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
