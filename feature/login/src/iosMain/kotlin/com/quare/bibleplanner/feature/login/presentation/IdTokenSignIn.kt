package com.quare.bibleplanner.feature.login.presentation

import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.login.presentation.model.SocialSignInResult
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Apple
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.exceptions.HttpRequestException

/*
 * Why: SwiftUI gets the ID token from Sign in with Apple or Google Sign-In itself, so no Compose composition holds the
 * sign-in, and supabase signs in with that token here. The result is the one the login ViewModel takes from Android's
 * launcher too, and the ViewModel closes the sheet once the session arrives.
 */
class IdTokenSignIn internal constructor(
    private val supabaseClient: SupabaseClient,
) {
    // Why: Apple and Google sign a hash of the nonce into the token, and supabase checks it against the raw one.
    suspend fun signInWithApple(
        idToken: String,
        rawNonce: String,
    ): SocialSignInResult = signIn {
        this.idToken = idToken
        provider = Apple
        nonce = rawNonce
    }

    suspend fun signInWithGoogle(
        idToken: String,
        accessToken: String,
        rawNonce: String,
    ): SocialSignInResult = signIn {
        this.idToken = idToken
        provider = Google
        this.accessToken = accessToken
        nonce = rawNonce
    }

    private suspend fun signIn(config: IDToken.Config.() -> Unit): SocialSignInResult = suspendRunCatching {
        supabaseClient.auth.signInWith(IDToken) { config() }
    }.fold(
        onSuccess = { SocialSignInResult.Success },
        onFailure = { throwable ->
            if (throwable is HttpRequestException) {
                SocialSignInResult.NetworkError
            } else {
                SocialSignInResult.Error(
                    throwable,
                )
            }
        },
    )
}
