package com.quare.bibleplanner.feature.deleteprogress.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.books.domain.usecase.ResetAllProgressUseCase
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.deleteprogress.presentation.model.DeleteAllProgressUiAction
import com.quare.bibleplanner.feature.deleteprogress.presentation.model.DeleteAllProgressUiEvent
import com.quare.bibleplanner.feature.deleteprogress.presentation.model.DeleteAllProgressUiState
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class DeleteAllProgressViewModel internal constructor(
    private val resetAllProgress: ResetAllProgressUseCase,
    private val navigator: Navigator,
    private val sessionStatus: StateFlow<SessionStatus>,
    trackEvent: TrackEvent,
) : TrackedViewModel<DeleteAllProgressUiEvent>(trackEvent) {
    private val successFeedbackDuration: Duration = 700.milliseconds

    /*
     * Why: only a plain signed-out session has no cloud copy. One that failed to refresh, or is still starting,
     * pushes the reset once it recovers, so the confirmation must not say the reset stays on this device. Read
     * again each time the confirmation shows, since the session may have ended while the reset ran.
     */
    private val isSignedIn: Boolean
        get() = sessionStatus.value !is SessionStatus.NotAuthenticated

    val uiState: StateFlow<DeleteAllProgressUiState>
        field = MutableStateFlow<DeleteAllProgressUiState>(DeleteAllProgressUiState.Idle(isSignedIn))

    val uiAction: SharedFlow<DeleteAllProgressUiAction>
        field = MutableSharedFlow<DeleteAllProgressUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<DeleteAllProgressUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<DeleteAllProgressUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    override fun handleEvent(event: DeleteAllProgressUiEvent) {
        when (event) {
            DeleteAllProgressUiEvent.OnConfirmDelete -> {
                viewModelScope.launch {
                    uiState.update { DeleteAllProgressUiState.Loading }
                    suspendRunCatching { resetAllProgress() }
                        .onSuccess {
                            trackEvent(
                                name = AnalyticsEventNames.PROGRESS_RESET_CONFIRMED,
                                params = emptyMap(),
                            )
                            uiState.update { DeleteAllProgressUiState.Success }
                            delay(successFeedbackDuration)
                            navigator.navigateBack()
                        }.onFailure {
                            uiState.update { DeleteAllProgressUiState.Idle(isSignedIn) }
                            uiAction.emit(DeleteAllProgressUiAction.ShowError)
                        }
                }
            }

            DeleteAllProgressUiEvent.OnCancel -> {
                viewModelScope.launch {
                    navigator.navigateBack()
                }
            }
        }
    }
}
