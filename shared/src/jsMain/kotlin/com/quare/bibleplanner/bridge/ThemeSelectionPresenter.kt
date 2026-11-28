@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.themeselection.presentation.ThemeSelectionViewModel
import com.quare.bibleplanner.feature.themeselection.presentation.model.ThemeSelectionUiEvent
import org.koin.mp.KoinPlatform

/*
 * Why: the theme sheet as plain values: themes are "light", "dark" and "system" in the ViewModel's order with the
 * active one marked, selectedContrast is "standard", "medium" or "high", and isDynamicColorsOn is null where the
 * platform has no dynamic colors (the web among them), so the sheet leaves the toggle out.
 */
class JsThemeSelectionState internal constructor(
    val themes: Array<JsThemeOption>,
    val isDynamicColorsOn: Boolean?,
    val selectedContrast: String,
    val isSyncEnabled: Boolean,
    val isLoggedIn: Boolean,
)

class JsThemeOption internal constructor(
    val theme: String,
    val isActive: Boolean,
)

/*
 * Why: the JS analogue of NativeViewModels.createThemeSelection(), a sheet route over the profile. The ViewModel
 * stores the choice, which AppPreferencesPresenter reports to the page, and closes the sheet through the back stack.
 */
class ThemeSelectionPresenter {
    private val holder = ViewModelHolder(ThemeSelectionViewModel::class) { KoinPlatform.getKoin().get() }

    // Why: null until the stored theme loads; the ViewModel's first value has no options yet.
    fun observeState(onChange: (JsThemeSelectionState?) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    // Why: a key the ViewModel doesn't have is ignored, here and below.
    fun handleThemeSelect(theme: String) {
        val selected = theme.toThemeOrNull() ?: return
        send(ThemeSelectionUiEvent.OnThemeSelected(selected))
    }

    fun handleContrastSelect(contrast: String) {
        val selected = contrast.toContrastTypeOrNull() ?: return
        send(ThemeSelectionUiEvent.OnContrastSelected(selected))
    }

    fun handleDynamicColorsToggle(isOn: Boolean) {
        send(ThemeSelectionUiEvent.MaterialYouToggleClicked(isOn))
    }

    fun handleDynamicColorsInfoClick() {
        send(ThemeSelectionUiEvent.MaterialYouInfoClicked)
    }

    fun handleSyncToggle(isOn: Boolean) {
        send(ThemeSelectionUiEvent.SyncToggleClicked(isOn))
    }

    fun handleSyncBlockedClick() {
        send(ThemeSelectionUiEvent.SyncToggleBlockedClicked)
    }

    fun handleDismiss() {
        send(ThemeSelectionUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: ThemeSelectionUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
