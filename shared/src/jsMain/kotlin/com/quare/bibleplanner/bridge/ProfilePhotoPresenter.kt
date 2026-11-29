@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.editprofile.presentation.model.ProfilePhotoUiAction
import com.quare.bibleplanner.feature.editprofile.presentation.model.ProfilePhotoUiEvent
import com.quare.bibleplanner.feature.editprofile.presentation.viewmodel.ProfilePhotoViewModel
import org.koin.mp.KoinPlatform
import org.w3c.files.File

/*
 * Why: TypeScript can't use a Loadable or the sealed AvatarSource, so the photo crosses as plain values: photoUrl is
 * the remote photo, null for none or for one picked and not uploaded yet (the initials show), and the two flags say
 * which of the shared sheet's rows apply (going back to the provider's photo, removing the shown one).
 */
class JsProfilePhotoState internal constructor(
    val isLoading: Boolean,
    val displayName: String?,
    val photoUrl: String?,
    val canUseProviderPhoto: Boolean,
    val canRemovePhoto: Boolean,
)

/*
 * Why: the photo sheet (isSheet) and the expanded photo over the profile share ProfilePhotoViewModel as they do in
 * Compose, and act on its actions as their Compose entries do: the sheet closes once the photo changes and gives way to
 * the crop route, which the expanded photo, staying open, opens above itself. The web picks the photo with its own file
 * input straight from the click (browsers only open one from a user's click), so the gallery action is left alone, and
 * the camera is never offered. Each route closes itself from its UI, so handleDismiss() pops it through the Navigator.
 */
class ProfilePhotoPresenter(
    isSheet: Boolean,
) {
    private val koin = KoinPlatform.getKoin()
    private val holder = ViewModelHolder(ProfilePhotoViewModel::class) { koin.get() }
    private val navigator = koin.get<Navigator>()
    private val navigationWatch = holder.viewModel.actionWatcher.observe { action ->
        when (action) {
            ProfilePhotoUiAction.PhotoChanged -> if (isSheet) navigator.navigateBack()

            is ProfilePhotoUiAction.OpenCrop -> if (isSheet) {
                navigator.navigateReplacingTop(action.route)
            } else {
                navigator.navigate(action.route)
            }

            ProfilePhotoUiAction.LaunchGalleryPicker,
            ProfilePhotoUiAction.LaunchCameraPicker,
            is ProfilePhotoUiAction.ShowSnackbar,
            -> Unit
        }
    }

    fun observeState(onChange: (JsProfilePhotoState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    /*
     * Why: key is "photo_synced" or "photo_removed" (or another EditProfileMessage's lowercase name), which the web
     * translates. The sheet's message follows its close, so the web shows it on the root's snackbar.
     */
    fun observeMessage(onMessage: (String) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            if (action is ProfilePhotoUiAction.ShowSnackbar) onMessage(action.message.name.lowercase())
        }
        return JsWatch(watch::cancel)
    }

    fun handleUseProviderPhotoClick() {
        holder.viewModel.onEvent(ProfilePhotoUiEvent.OnUseProviderPhotoClick)
    }

    fun handleRemovePhotoClick() {
        holder.viewModel.onEvent(ProfilePhotoUiEvent.OnRemovePhotoClick)
    }

    // Why: tracks the gallery pick as Compose does; the web has already opened its file input from the same click.
    fun handlePickFromGalleryClick() {
        holder.viewModel.onEvent(ProfilePhotoUiEvent.OnPickFromGalleryClick)
    }

    // Why: the file the web's input picked (null when closed); the ViewModel checks its size and opens the crop.
    fun handleImagePicked(file: File?) {
        holder.viewModel.onEvent(ProfilePhotoUiEvent.OnImagePicked(file?.toPlatformFile()))
    }

    fun handleDismiss() {
        navigator.navigateBack()
    }

    fun dispose() {
        navigationWatch.cancel()
        holder.clear()
    }
}
