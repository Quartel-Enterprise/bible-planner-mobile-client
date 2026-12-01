package com.quare.bibleplanner.feature.login.presentation

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.model.route.getSheetPane
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent
import com.quare.bibleplanner.feature.login.presentation.utils.LoginUiActionCollector
import com.quare.bibleplanner.ui.utils.sheet.SheetExitAnimationEffect
import com.quare.bibleplanner.ui.utils.sheet.rememberSheetCloseGuard
import org.jetbrains.compose.resources.getString
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
fun EntryProviderScope<NavKey>.loginRoot() {
    entry<LoginNavRoute>(metadata = getSheetPane()) { route ->
        val notifyResultViaSnackbar = route.notifyResultViaSnackbar
        val appSnackbarController = koinInject<AppSnackbarController>()
        val viewModel = koinViewModel<LoginViewModel>()
        val sheetCloseGuard = rememberSheetCloseGuard()
        val onEvent: (LoginUiEvent) -> Unit = { event ->
            if (event == LoginUiEvent.DismissClick || event == LoginUiEvent.NotNowClick) {
                sheetCloseGuard.close { viewModel.onEvent(event) }
            } else {
                viewModel.onEvent(event)
            }
        }
        val nativeSignInStates = rememberNativeSignInStates(onResult = onEvent)
        val sheetState = rememberModalBottomSheetState()
        val state by viewModel.state.collectAsState()
        SheetExitAnimationEffect(
            animateOut = sheetState::hide,
            animateBackIn = sheetState::show,
        )
        LoginUiActionCollector(
            uiActionFlow = viewModel.uiAction,
            onLoginResult = { message ->
                if (notifyResultViaSnackbar) {
                    appSnackbarController.show(
                        AppSnackbarMessage.Resource(
                            loadText = { getString(message) },
                            isDismissible = false,
                        ),
                    )
                }
            },
        )
        LoginBottomSheet(
            sheetState = sheetState,
            isClosing = sheetCloseGuard.isClosing,
            onEvent = onEvent,
            onProviderClick = { provider ->
                nativeSignInStates[provider]?.let { nativeSignInState ->
                    onEvent(LoginUiEvent.SocialLoginClick(provider, nativeSignInState))
                }
            },
            enableProviders = state.enabledProviders,
            loadingProvider = state.loadingProvider,
            error = state.error,
        )
        if (state.showGoogleSignInUnavailableDialog) {
            GoogleSignInUnavailableDialog(onEvent = onEvent)
        }
    }
}
