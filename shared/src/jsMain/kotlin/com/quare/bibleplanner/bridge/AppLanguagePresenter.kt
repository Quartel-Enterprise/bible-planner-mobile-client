@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.applanguage.presentation.AppLanguageViewModel
import com.quare.bibleplanner.feature.applanguage.presentation.model.AppLanguageUiEvent
import org.koin.mp.KoinPlatform

// Why: the languages as the web's locale tags ("en", "pt-BR", "es"), in the ViewModel's order.
class JsAppLanguageState internal constructor(
    val selectedLanguage: String,
    val languages: Array<String>,
    val isSyncEnabled: Boolean,
    val isLoggedIn: Boolean,
)

/*
 * Why: the JS analogue of NativeViewModels.createAppLanguage(), a sheet route over the profile. Its ApplyLanguage
 * action isn't watched: the stored language reaches the page through AppPreferencesPresenter, as iOS follows the
 * language the shared code writes, and the ViewModel closes the sheet itself once it is stored.
 */
class AppLanguagePresenter {
    private val holder = ViewModelHolder(AppLanguageViewModel::class) { KoinPlatform.getKoin().get() }

    fun observeState(onChange: (JsAppLanguageState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    // Why: a tag the app doesn't have is ignored.
    fun handleLanguageSelect(locale: String) {
        val language = locale.toLanguageOrNull() ?: return
        send(AppLanguageUiEvent.OnLanguageSelected(language))
    }

    fun handleSyncToggle(isOn: Boolean) {
        send(AppLanguageUiEvent.SyncToggleClicked(isOn))
    }

    fun handleSyncBlockedClick() {
        send(AppLanguageUiEvent.SyncToggleBlockedClicked)
    }

    fun handleDismiss() {
        send(AppLanguageUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: AppLanguageUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
