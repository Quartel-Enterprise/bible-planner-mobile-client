package com.quare.bibleplanner.feature.login.presentation

import com.quare.bibleplanner.feature.login.domain.model.LoginProvider

/*
 * Why: the Result only reports whether the flow started; the sign-in outcome arrives via
 * SocialAuthResult (Android/iOS) or supabase sessionStatus (desktop and web, GoTrue OAuth).
 */
fun interface SignInStarter {
    suspend operator fun invoke(provider: LoginProvider): Result<Unit>
}
