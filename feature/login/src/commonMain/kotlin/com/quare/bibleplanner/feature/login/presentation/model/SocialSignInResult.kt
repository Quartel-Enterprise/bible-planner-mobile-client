package com.quare.bibleplanner.feature.login.presentation.model

/*
 * Why: the outcome of a native Google or Apple sign-in, in the app's own type, so the login API names no compose-auth
 * type: compose-auth only exists on Android and iOS, and Swift can build these without it.
 */
sealed interface SocialSignInResult {
    data object Success : SocialSignInResult

    data object ClosedByUser : SocialSignInResult

    data object NetworkError : SocialSignInResult

    data class Error(
        val exception: Throwable?,
    ) : SocialSignInResult
}
