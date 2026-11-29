@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.editprofile.presentation.model.ProfilePhotoUiAction
import com.quare.bibleplanner.feature.editprofile.presentation.model.ProfilePhotoUiEvent
import com.quare.bibleplanner.feature.editprofile.presentation.viewmodel.ProfilePhotoViewModel
import org.koin.mp.KoinPlatform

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
 * Why: the photo sheet (closesOnPhotoChange, as the shared sheet closes once the photo changes) and the expanded photo
 * over the profile, which stays open, share ProfilePhotoViewModel as they do in Compose. The web only offers what it
 * can finish: picking a new photo opens the shared crop route, which holds a Compose ImageBitmap the web can't draw.
 * Each route closes itself from its UI, so handleDismiss() pops it through the Navigator.
 */
class ProfilePhotoPresenter(
    closesOnPhotoChange: Boolean,
) {
    private val koin = KoinPlatform.getKoin()
    private val holder = ViewModelHolder(ProfilePhotoViewModel::class) { koin.get() }
    private val navigator = koin.get<Navigator>()
    private val closeWatch = holder.viewModel.actionWatcher.observe { action ->
        if (closesOnPhotoChange && action == ProfilePhotoUiAction.PhotoChanged) navigator.navigateBack()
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

    fun handleDismiss() {
        navigator.navigateBack()
    }

    fun dispose() {
        closeWatch.cancel()
        holder.clear()
    }
}
