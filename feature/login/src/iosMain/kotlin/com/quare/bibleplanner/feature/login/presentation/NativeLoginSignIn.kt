package com.quare.bibleplanner.feature.login.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent
import io.github.jan.supabase.compose.auth.composable.NativeSignInState

/*
 * Why: the SwiftUI login sheet starts the shared sign-in flow without naming compose-auth types, which the Shared
 * framework doesn't export: it asks this for the click event that carries the provider's remembered state.
 */
class NativeLoginSignIn internal constructor(
    private val states: Map<LoginProvider, NativeSignInState>,
) {
    fun createClickEvent(provider: LoginProvider): LoginUiEvent? = states[provider]?.let { state ->
        LoginUiEvent.SocialLoginClick(
            provider = provider,
            nativeSignInState = state,
        )
    }
}

@Composable
fun rememberNativeLoginSignIn(onResult: (LoginUiEvent) -> Unit): NativeLoginSignIn {
    val states = rememberNativeSignInStates(onResult = onResult)
    return remember(states) { NativeLoginSignIn(states) }
}
