package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.feature.login.presentation.NativeLoginSignIn
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent

/*
 * Why: compose-auth starts a native sign-in only from a state remembered in a composition, so the login entry
 * remembers them in the Compose root and hands them to the SwiftUI sheet, which sends every event to its ViewModel.
 * The entry stays until the sheet has slid away (dismissSheet's callback), so a result that arrives as the route pops
 * (the session appears before compose-auth reports success) still reaches the ViewModel.
 */
interface NativeLoginScreen : NativeSheetScreen {
    fun onSignInReady(signIn: NativeLoginSignIn)

    fun onSignInResult(event: LoginUiEvent)

    fun dismissSheet(onDismissed: () -> Unit)
}
