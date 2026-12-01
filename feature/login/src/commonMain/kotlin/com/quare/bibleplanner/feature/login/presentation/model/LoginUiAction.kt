package com.quare.bibleplanner.feature.login.presentation.model

import com.quare.bibleplanner.feature.login.domain.model.LoginProvider

sealed interface LoginUiAction {
    data class NotifyLoginResult(
        val message: LoginResultMessage,
    ) : LoginUiAction

    // Why: a native sign-in starts only from the states the login sheet's own composition remembers (NativeSignInLauncher).
    data class StartNativeSignIn(
        val provider: LoginProvider,
    ) : LoginUiAction
}
