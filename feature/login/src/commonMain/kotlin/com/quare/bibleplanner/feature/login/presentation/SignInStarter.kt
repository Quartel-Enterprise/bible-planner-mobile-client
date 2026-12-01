package com.quare.bibleplanner.feature.login.presentation

import com.quare.bibleplanner.feature.login.domain.model.LoginProvider

/*
 * Why: the Result only reports whether the flow started. A browser sign-in (desktop, web) starts here and its outcome
 * arrives via supabase sessionStatus; a native one (Android, iOS) only starts from compose-auth states remembered in
 * the login sheet's composition, so the starter answers IN_UI and the ViewModel asks that composition to start it
 * (LoginUiAction.StartNativeSignIn), which reports the outcome as a SocialAuthResult.
 */
fun interface SignInStarter {
    suspend operator fun invoke(provider: LoginProvider): Result<SignInStart>
}
