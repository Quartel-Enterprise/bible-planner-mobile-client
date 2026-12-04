package com.quare.bibleplanner.feature.releasenotes.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.feature.releasenotes.domain.usecase.ObserveReleaseNotes
import com.quare.bibleplanner.feature.releasenotes.domain.usecase.RefreshReleaseNotes
import com.quare.bibleplanner.feature.releasenotes.domain.utils.GITHUB_REPOSITORY_SLUG
import com.quare.bibleplanner.feature.releasenotes.presentation.factory.ReleaseNotesUiStateFactory
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesTab
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiAction
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiEvent
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ReleaseNotesViewModel internal constructor(
    private val uiStateFactory: ReleaseNotesUiStateFactory,
    private val observeReleaseNotes: ObserveReleaseNotes,
    private val refreshReleaseNotes: RefreshReleaseNotes,
    private val navigator: Navigator,
    val platform: Platform,
    trackEvent: TrackEvent,
) : TrackedViewModel<ReleaseNotesUiEvent>(trackEvent) {
    val uiState: StateFlow<ReleaseNotesUiState>
        field = MutableStateFlow(uiStateFactory.createInitialState())

    private val _uiAction = Channel<ReleaseNotesUiAction>()
    val uiAction = _uiAction.receiveAsFlow()

    // Why: the web can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<ReleaseNotesUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<ReleaseNotesUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    init {
        observeNotes()
        refreshNotes()
    }

    override fun handleEvent(event: ReleaseNotesUiEvent) {
        when (event) {
            is ReleaseNotesUiEvent.OnTabSelected -> selectTab(event.tab)

            ReleaseNotesUiEvent.OnBackClicked -> navigator.navigateBack()

            ReleaseNotesUiEvent.OnGithubAllReleasesClicked -> {
                viewModelScope.launch {
                    _uiAction.send(
                        ReleaseNotesUiAction.OpenUrl(ALL_RELEASES_LINK),
                    )
                }
            }

            is ReleaseNotesUiEvent.OnGithubVersionClicked -> {
                viewModelScope.launch {
                    _uiAction.send(
                        ReleaseNotesUiAction.OpenUrl("$ALL_RELEASES_PREFIX${event.version}"),
                    )
                }
            }
        }
    }

    private fun selectTab(tab: ReleaseNotesTab) {
        val state = uiState.value as? ReleaseNotesUiState.Success ?: return
        if (state.currentTab == tab) return
        trackEvent(
            name = AnalyticsEventNames.RELEASE_NOTES_TAB_SELECTED,
            params = mapOf(AnalyticsParams.TAB to tab.name.lowercase()),
        )
        uiState.value = state.copy(currentTab = tab)
    }

    private fun observeNotes() {
        observeReleaseNotes()
            .onEach { notes ->
                uiState.update { state ->
                    uiStateFactory.create(
                        notes = notes,
                        selectedTab = (state as? ReleaseNotesUiState.Success)?.currentTab,
                    )
                }
            }.catch { uiState.value = ReleaseNotesUiState.Error }
            .launchIn(viewModelScope)
    }

    // Why: a refresh that fails leaves the notes already on screen, the saved or the bundled ones.
    private fun refreshNotes() {
        viewModelScope.launch {
            refreshReleaseNotes()
        }
    }

    companion object {
        private const val ALL_RELEASES_LINK =
            "https://github.com/$GITHUB_REPOSITORY_SLUG/releases"
        private const val ALL_RELEASES_PREFIX = "$ALL_RELEASES_LINK/tag/"
    }
}
