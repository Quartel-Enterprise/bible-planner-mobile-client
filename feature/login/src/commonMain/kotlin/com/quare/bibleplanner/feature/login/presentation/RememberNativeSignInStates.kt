package com.quare.bibleplanner.feature.login.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.compose.auth.composable.GoogleDialogType
import io.github.jan.supabase.compose.auth.composable.NativeSignInState
import io.github.jan.supabase.compose.auth.composable.rememberSignInWithApple
import io.github.jan.supabase.compose.auth.composable.rememberSignInWithGoogle
import io.github.jan.supabase.compose.auth.composeAuth
import org.koin.compose.koinInject

/*
 * Why: compose-auth only starts a native sign-in from a state remembered in a composition, so the Compose sheet and
 * the SwiftUI one (whose entry still composes in the Compose root) both start the same flow from these.
 */
@Composable
internal fun rememberNativeSignInStates(onResult: (LoginUiEvent) -> Unit): Map<LoginProvider, NativeSignInState> {
    val composeAuth = koinInject<SupabaseClient>().composeAuth
    val googleSignInState = composeAuth.rememberSignInWithGoogle(
        onResult = { result -> onResult(LoginUiEvent.SocialAuthResult(LoginProvider.GOOGLE, result)) },
        type = GoogleDialogType.BOTTOM_SHEET,
    )
    val appleSignInState = composeAuth.rememberSignInWithApple(
        onResult = { result -> onResult(LoginUiEvent.SocialAuthResult(LoginProvider.APPLE, result)) },
    )
    return remember(googleSignInState, appleSignInState) {
        mapOf(
            LoginProvider.GOOGLE to googleSignInState,
            LoginProvider.APPLE to appleSignInState,
        )
    }
}
