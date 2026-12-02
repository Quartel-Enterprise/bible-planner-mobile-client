package com.quare.bibleplanner.feature.login.presentation

import com.quare.bibleplanner.feature.login.domain.model.LoginProvider

/*
 * Why: Android, iOS and macOS only; compose-auth on JVM falls back to OAuth and redirects to the
 * project's Site URL instead of the app, so desktop uses JvmSignInStarter. Android has
 * no native Apple sign-in and falls back to OAuth in a Custom Tab.
 */
internal object NativeSignInStarter : SignInStarter {
    override suspend fun invoke(provider: LoginProvider): Result<SignInStart> = Result.success(SignInStart.IN_UI)
}
