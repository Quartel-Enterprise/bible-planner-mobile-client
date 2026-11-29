@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditNameUiAction
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditNameUiEvent
import com.quare.bibleplanner.feature.editprofile.presentation.viewmodel.EditNameViewModel
import org.koin.mp.KoinPlatform

// Why: TypeScript can't use a Loadable; currentName is null while it loads and for a profile without a name.
class JsEditNameState internal constructor(
    val isLoading: Boolean,
    val currentName: String?,
)

/*
 * Why: the edit name dialog, a dialog route. Its ViewModel saves the name and closes the route; the shared dialog's
 * Cancel closes it from the UI instead, so handleDismiss() pops it through the Navigator, as the Compose dialog does.
 */
class EditNamePresenter {
    private val koin = KoinPlatform.getKoin()
    private val holder = ViewModelHolder(EditNameViewModel::class) { koin.get() }
    private val navigator = koin.get<Navigator>()

    fun observeState(onChange: (JsEditNameState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    // Why: emitted as the dialog closes, so the web shows it on the root's snackbar.
    fun observeNameUpdated(onUpdated: () -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                EditNameUiAction.NotifyNameUpdated -> onUpdated()
            }
        }
        return JsWatch(watch::cancel)
    }

    fun handleSave(name: String) {
        holder.viewModel.onEvent(EditNameUiEvent.OnSaveClick(name))
    }

    fun handleDismiss() {
        navigator.navigateBack()
    }

    fun dispose() {
        holder.clear()
    }
}
