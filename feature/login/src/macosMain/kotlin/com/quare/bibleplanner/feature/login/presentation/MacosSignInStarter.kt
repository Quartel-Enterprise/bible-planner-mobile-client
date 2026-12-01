package com.quare.bibleplanner.feature.login.presentation

import com.quare.bibleplanner.feature.login.domain.model.LoginProvider

/*
 * Why: the macOS app shows the login route as not available yet, since compose-auth's Google and Apple sign-in has
 * no macOS artifact and the browser flow needs a redirect the Mac app doesn't register yet. Nothing starts a sign-in
 * there, and one that did would fail instead of waiting forever.
 */
internal object MacosSignInStarter : SignInStarter {
    override suspend fun invoke(provider: LoginProvider): Result<SignInStart> =
        Result.failure(UnsupportedOperationException("Signing in with $provider is not available on macOS yet"))
}
