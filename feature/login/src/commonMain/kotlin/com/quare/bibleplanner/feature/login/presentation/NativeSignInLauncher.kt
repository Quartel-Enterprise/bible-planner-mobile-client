package com.quare.bibleplanner.feature.login.presentation

import androidx.compose.runtime.Composable
import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent

// Why: starts a provider's native sign-in from the states its login sheet's composition remembers.
fun interface NativeSignInLauncher {
    fun start(provider: LoginProvider)
}

/*
 * Why: remembers the native Google and Apple sign-in states (compose-auth, Android and iOS only) in the login sheet's
 * composition, which is the only place they start from; the sheet starts them on LoginUiAction.StartNativeSignIn and
 * gets each outcome back as a SocialAuthResult. The desktop and the web never ask for it (their starters answer
 * STARTED), so there it starts nothing.
 */
@Composable
expect fun rememberNativeSignInLauncher(onResult: (LoginUiEvent) -> Unit): NativeSignInLauncher
