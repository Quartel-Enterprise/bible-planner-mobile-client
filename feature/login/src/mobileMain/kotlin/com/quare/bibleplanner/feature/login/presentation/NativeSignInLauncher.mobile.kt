package com.quare.bibleplanner.feature.login.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent
import com.quare.bibleplanner.feature.login.presentation.model.SocialSignInResult
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.compose.auth.composable.GoogleDialogType
import io.github.jan.supabase.compose.auth.composable.NativeSignInResult
import io.github.jan.supabase.compose.auth.composable.rememberSignInWithApple
import io.github.jan.supabase.compose.auth.composable.rememberSignInWithGoogle
import io.github.jan.supabase.compose.auth.composeAuth
import org.koin.compose.koinInject

@Composable
actual fun rememberNativeSignInLauncher(onResult: (LoginUiEvent) -> Unit): NativeSignInLauncher {
    val composeAuth = koinInject<SupabaseClient>().composeAuth
    val googleSignInState = composeAuth.rememberSignInWithGoogle(
        onResult = { result -> onResult(result.toAuthResultEvent(LoginProvider.GOOGLE)) },
        type = GoogleDialogType.BOTTOM_SHEET,
    )
    val appleSignInState = composeAuth.rememberSignInWithApple(
        onResult = { result -> onResult(result.toAuthResultEvent(LoginProvider.APPLE)) },
    )
    return remember(googleSignInState, appleSignInState) {
        NativeSignInLauncher { provider ->
            when (provider) {
                LoginProvider.GOOGLE -> googleSignInState.startFlow()
                LoginProvider.APPLE -> appleSignInState.startFlow()
            }
        }
    }
}

private fun NativeSignInResult.toAuthResultEvent(provider: LoginProvider): LoginUiEvent.SocialAuthResult =
    LoginUiEvent.SocialAuthResult(
        provider = provider,
        result = when (this) {
            is NativeSignInResult.Success -> SocialSignInResult.Success
            is NativeSignInResult.ClosedByUser -> SocialSignInResult.ClosedByUser
            is NativeSignInResult.NetworkError -> SocialSignInResult.NetworkError
            is NativeSignInResult.Error -> SocialSignInResult.Error(exception)
        },
    )
