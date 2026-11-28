package com.quare.bibleplanner.feature.deleteaccount.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetSubscriptionStatusFlowUseCase
import com.quare.bibleplanner.feature.deleteaccount.domain.usecase.DeleteAccount
import com.quare.bibleplanner.feature.deleteaccount.domain.usecase.DeleteAccountPhase
import com.quare.bibleplanner.feature.deleteaccount.domain.usecase.DeleteAccountProgress
import com.quare.bibleplanner.feature.deleteaccount.presentation.model.DeleteAccountUiAction
import com.quare.bibleplanner.feature.deleteaccount.presentation.model.DeleteAccountUiEvent
import com.quare.bibleplanner.feature.deleteaccount.presentation.model.DeleteAccountUiState
import com.quare.bibleplanner.feature.deleteaccount.presentation.model.DeleteAccountUiStatus
import com.quare.bibleplanner.feature.deleteaccount.presentation.provider.GetConfirmationKeyword
import com.quare.bibleplanner.ui.utils.presentation.TrackedViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class DeleteAccountViewModel internal constructor(
    private val deleteAccount: DeleteAccount,
    private val navigator: Navigator,
    getConfirmationKeyword: GetConfirmationKeyword,
    getSubscriptionStatusFlow: GetSubscriptionStatusFlowUseCase,
    trackEvent: TrackEvent,
) : TrackedViewModel<DeleteAccountUiEvent>(trackEvent) {
    private val logger = Logger.withTag(LOG_TAG)

    private val successFeedbackDuration: Duration = 700.milliseconds

    private var confirmationKeyword: String? = null

    val uiState: StateFlow<DeleteAccountUiState>
        field = MutableStateFlow<DeleteAccountUiState>(
            DeleteAccountUiState(
                status = DeleteAccountUiStatus.Idle,
                confirmationText = "",
                isConfirmEnabled = false,
                isProUser = false,
                subscriptionStore = null,
                confirmationKeyword = null,
            ),
        )

    val uiAction: SharedFlow<DeleteAccountUiAction>
        field = MutableSharedFlow<DeleteAccountUiAction>()

    init {
        viewModelScope.launch {
            val keyword = getConfirmationKeyword()
            confirmationKeyword = keyword
            uiState.update {
                it.copy(
                    confirmationKeyword = keyword,
                    isConfirmEnabled = it.confirmationText.matchesKeyword(),
                )
            }
        }
        getSubscriptionStatusFlow()
            .onEach { status -> uiState.update { it.withSubscription(status) } }
            .launchIn(viewModelScope)
    }

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<DeleteAccountUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<DeleteAccountUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    override fun handleEvent(event: DeleteAccountUiEvent) {
        when (event) {
            is DeleteAccountUiEvent.OnConfirmationTextChange -> updateConfirmationText(event.text)
            DeleteAccountUiEvent.OnConfirmDelete -> performDeletion()
            DeleteAccountUiEvent.OnCancel -> if (isIdle) navigator.navigateBack()
            DeleteAccountUiEvent.OnDismiss -> if (isIdle) navigator.navigateBack()
        }
    }

    private fun DeleteAccountUiState.withSubscription(status: SubscriptionStatus?): DeleteAccountUiState {
        val pro = status as? SubscriptionStatus.Pro
        return copy(
            isProUser = pro != null,
            subscriptionStore = pro?.store,
        )
    }

    private val isIdle: Boolean
        get() = uiState.value.status == DeleteAccountUiStatus.Idle

    private fun updateConfirmationText(text: String) {
        uiState.update {
            it.copy(
                confirmationText = text,
                isConfirmEnabled = text.matchesKeyword(),
            )
        }
    }

    private fun performDeletion() {
        val state = uiState.value
        if (!state.isConfirmEnabled || !isIdle) return
        trackEvent(
            name = AnalyticsEventNames.ACCOUNT_DELETE_CONFIRMED,
            params = mapOf(AnalyticsParams.IS_PRO to state.isProUser),
        )
        deleteAccount()
            .onEach { progress ->
                when (progress) {
                    is DeleteAccountProgress.InProgress ->
                        uiState.update { it.copy(status = DeleteAccountUiStatus.Deleting(progress.phase)) }

                    is DeleteAccountProgress.Finished -> progress.result.handleDeletion()
                }
            }.launchIn(viewModelScope)
    }

    private suspend fun Result<Unit>.handleDeletion() {
        onSuccess {
            uiState.update { it.copy(status = DeleteAccountUiStatus.Deleted) }
            delay(successFeedbackDuration)
            uiAction.emit(DeleteAccountUiAction.NotifySuccess)
            navigator.navigateBack()
        }.onFailure { throwable ->
            val reason = getFailureReason()
            logger.e(throwable) { "Account deletion failed during $reason" }
            trackEvent(
                name = AnalyticsEventNames.ACCOUNT_DELETE_FAILED,
                params = mapOf(AnalyticsParams.REASON to reason),
            )
            uiState.update { it.copy(status = DeleteAccountUiStatus.Idle) }
            uiAction.emit(DeleteAccountUiAction.ShowError)
        }
    }

    private fun getFailureReason(): String {
        val status = uiState.value.status
        return if (status is DeleteAccountUiStatus.Deleting && status.phase == DeleteAccountPhase.CLOSING_ACCOUNT) {
            REASON_CLOSE_SESSION
        } else {
            REASON_DELETE_REQUEST
        }
    }

    private fun String.matchesKeyword(): Boolean {
        val keyword = confirmationKeyword ?: return false
        return trim().equals(keyword, ignoreCase = true)
    }

    private companion object {
        const val LOG_TAG = "DeleteAccount"
        const val REASON_DELETE_REQUEST = "delete_request"
        const val REASON_CLOSE_SESSION = "close_session"
    }
}
