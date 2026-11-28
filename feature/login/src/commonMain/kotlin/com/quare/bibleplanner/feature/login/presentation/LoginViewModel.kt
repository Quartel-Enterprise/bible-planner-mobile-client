package com.quare.bibleplanner.feature.login.presentation

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserId
import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.feature.login.domain.usecase.IsNewAccount
import com.quare.bibleplanner.feature.login.presentation.factory.LoginUiStateFactory
import com.quare.bibleplanner.feature.login.presentation.mapper.ThrowableToLoginErrorMapper
import com.quare.bibleplanner.feature.login.presentation.model.LoginError
import com.quare.bibleplanner.feature.login.presentation.model.LoginResultMessage
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiAction
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiState
import com.quare.bibleplanner.ui.utils.observe
import com.quare.bibleplanner.ui.utils.presentation.TrackedViewModel
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.compose.auth.ComposeAuth
import io.github.jan.supabase.compose.auth.composable.NativeSignInResult
import io.github.jan.supabase.compose.auth.composeAuth
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel internal constructor(
    private val signInStarter: SignInStarter,
    private val throwableToLoginErrorMapper: ThrowableToLoginErrorMapper,
    private val isGoogleCredentialUnavailable: IsGoogleCredentialUnavailable,
    private val addGoogleAccountLauncher: AddGoogleAccountLauncher,
    private val isNewAccount: IsNewAccount,
    private val navigator: Navigator,
    supabaseClient: SupabaseClient,
    observeAuthenticatedUserId: ObserveAuthenticatedUserId,
    uiStateFactory: LoginUiStateFactory,
    pendingRedirectSignIn: PendingRedirectSignIn,
    trackEvent: TrackEvent,
) : TrackedViewModel<LoginUiEvent>(trackEvent) {
    val composeAuth: ComposeAuth = supabaseClient.composeAuth
    val state: StateFlow<LoginUiState>
        field = MutableStateFlow<LoginUiState>(uiStateFactory.create())

    val uiAction: SharedFlow<LoginUiAction>
        field = MutableSharedFlow<LoginUiAction>()

    // Why: the web's presenter can't collect a Flow; it observes the sheet through these, built only when it asks.
    val stateWatcher: FlowWatcher<LoginUiState> by lazy { FlowWatcher(state, viewModelScope) }

    val actionWatcher: FlowWatcher<LoginUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    init {
        // Why: a web sign-in comes back as a new page that restores this sheet; its session is that provider's result.
        var pendingRedirectProvider = pendingRedirectSignIn.take()
        observe(observeAuthenticatedUserId()) { userId ->
            if (userId != null) {
                pendingRedirectProvider?.let(::trackSignInSuccess)
                pendingRedirectProvider = null
                navigateBack()
            }
        }
    }

    override fun handleEvent(uiEvent: LoginUiEvent) {
        when (uiEvent) {
            LoginUiEvent.DismissClick -> navigator.navigateBack()

            is LoginUiEvent.SocialLoginClick -> {
                state.update {
                    it.copy(
                        loadingProvider = uiEvent.provider,
                        error = null,
                    )
                }
                viewModelScope.launch {
                    signInStarter(
                        provider = uiEvent.provider,
                        nativeSignInState = uiEvent.nativeSignInState,
                    ).onFailure { throwable ->
                        val error = throwableToLoginErrorMapper(throwable)
                        trackLoginFailed(
                            provider = uiEvent.provider,
                            reason = error.reasonParam,
                        )
                        state.update {
                            it.copy(
                                loadingProvider = null,
                                error = error,
                            )
                        }
                    }
                }
            }

            is LoginUiEvent.SocialAuthResult -> {
                trackAuthResult(uiEvent)
                state.update {
                    val result = uiEvent.result
                    if (result is NativeSignInResult.Success) {
                        it
                    } else {
                        it.copy(
                            loadingProvider = null,
                            error = findLoginErrorOrNull(result),
                            showGoogleSignInUnavailableDialog = result.hasNoGoogleCredential(),
                        )
                    }
                }
                notifyLoginResult(uiEvent.result)
            }

            LoginUiEvent.NotNowClick -> navigateBack()

            LoginUiEvent.AddGoogleAccountConfirmClick -> {
                addGoogleAccountLauncher()
                state.update { it.copy(showGoogleSignInUnavailableDialog = false) }
            }

            LoginUiEvent.DismissAddGoogleAccountDialog ->
                state.update { it.copy(showGoogleSignInUnavailableDialog = false) }
        }
    }

    private fun trackAuthResult(uiEvent: LoginUiEvent.SocialAuthResult) {
        when (val result = uiEvent.result) {
            is NativeSignInResult.Success -> trackSignInSuccess(uiEvent.provider)

            is NativeSignInResult.ClosedByUser -> trackLoginEvent(
                name = AnalyticsEventNames.LOGIN_CANCELLED,
                provider = uiEvent.provider,
            )

            else -> trackLoginFailed(
                provider = uiEvent.provider,
                reason = findLoginErrorOrNull(result)?.reasonParam ?: GOOGLE_UNAVAILABLE_REASON,
            )
        }
    }

    private fun trackSignInSuccess(provider: LoginProvider) {
        viewModelScope.launch {
            trackLoginEvent(
                name = if (isNewAccount()) AnalyticsEventNames.SIGN_UP else AnalyticsEventNames.LOGIN,
                provider = provider,
            )
        }
    }

    private fun findLoginErrorOrNull(result: NativeSignInResult): LoginError? = when (result) {
        is NativeSignInResult.Success, is NativeSignInResult.ClosedByUser -> null

        is NativeSignInResult.NetworkError -> LoginError.CONNECTION

        is NativeSignInResult.Error -> if (isGoogleCredentialUnavailable(result.exception)) {
            null
        } else {
            throwableToLoginErrorMapper(result.exception)
        }
    }

    private fun NativeSignInResult.hasNoGoogleCredential(): Boolean =
        this is NativeSignInResult.Error && isGoogleCredentialUnavailable(exception)

    private fun trackLoginEvent(
        name: String,
        provider: LoginProvider,
    ) {
        trackEvent(
            name = name,
            params = mapOf(AnalyticsParams.METHOD to provider.methodParam),
        )
    }

    private fun trackLoginFailed(
        provider: LoginProvider,
        reason: String,
    ) {
        trackEvent(
            name = AnalyticsEventNames.LOGIN_FAILED,
            params = mapOf(
                AnalyticsParams.METHOD to provider.methodParam,
                AnalyticsParams.REASON to reason,
            ),
        )
    }

    private val LoginProvider.methodParam: String
        get() = name.lowercase()

    private val LoginError.reasonParam: String
        get() = name.lowercase()

    private fun notifyLoginResult(result: NativeSignInResult) {
        val message = when {
            result is NativeSignInResult.Success -> LoginResultMessage.SUCCESS
            findLoginErrorOrNull(result) != null -> LoginResultMessage.ERROR
            else -> null
        } ?: return
        viewModelScope.launch {
            uiAction.emit(LoginUiAction.NotifyLoginResult(message))
        }
    }

    private fun navigateBack() {
        navigator.navigateBack()
    }

    private companion object {
        const val GOOGLE_UNAVAILABLE_REASON = "google_unavailable"
    }
}
