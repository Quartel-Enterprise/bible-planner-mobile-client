package com.quare.bibleplanner.feature.applanguage.presentation

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.loginwarning.LoginWarningReason
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.applanguage.domain.usecase.SetAppLanguage
import com.quare.bibleplanner.feature.applanguage.domain.usecase.SetLanguageSyncEnabled
import com.quare.bibleplanner.feature.applanguage.presentation.factory.AppLanguageUiStateFactory
import com.quare.bibleplanner.feature.applanguage.presentation.model.AppLanguageUiAction
import com.quare.bibleplanner.feature.applanguage.presentation.model.AppLanguageUiEvent
import com.quare.bibleplanner.feature.applanguage.presentation.model.AppLanguageUiState
import com.quare.bibleplanner.ui.utils.presentation.TrackedViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppLanguageViewModel internal constructor(
    private val setAppLanguage: SetAppLanguage,
    private val setLanguageSyncEnabled: SetLanguageSyncEnabled,
    private val navigator: Navigator,
    trackEvent: TrackEvent,
    factory: AppLanguageUiStateFactory,
) : TrackedViewModel<AppLanguageUiEvent>(trackEvent) {
    val uiAction: SharedFlow<AppLanguageUiAction>
        field = MutableSharedFlow<AppLanguageUiAction>()

    val uiState: StateFlow<AppLanguageUiState> = factory.create().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = factory.createInitial(),
    )

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<AppLanguageUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<AppLanguageUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    override fun handleEvent(event: AppLanguageUiEvent) {
        when (event) {
            is AppLanguageUiEvent.OnLanguageSelected -> selectLanguage(event.language)
            AppLanguageUiEvent.OnDismiss -> navigator.navigateBack()
            is AppLanguageUiEvent.SyncToggleClicked -> setSyncEnabled(event.isNewValueOn)
            AppLanguageUiEvent.SyncToggleBlockedClicked -> showLoginWarning()
        }
    }

    private fun setSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            setLanguageSyncEnabled(enabled)
        }
    }

    private fun showLoginWarning() {
        navigator.navigate(LoginWarningNavRoute(LoginWarningReason.Preferences.Language.key))
    }

    private fun selectLanguage(language: Language) {
        viewModelScope.launch {
            setAppLanguage(language)
            uiAction.emit(AppLanguageUiAction.ApplyLanguage(language))
            navigator.navigateBack()
        }
    }
}
