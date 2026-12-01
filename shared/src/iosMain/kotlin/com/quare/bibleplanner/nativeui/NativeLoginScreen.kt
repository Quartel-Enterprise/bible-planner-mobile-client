package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.feature.login.presentation.NativeSignInLauncher
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent

/*
 * Why: compose-auth starts a native sign-in only from a state remembered in a composition, so the login entry
 * remembers them in the Compose root and hands the SwiftUI sheet their launcher: the sheet starts it when its
 * ViewModel sends LoginUiAction.StartNativeSignIn, and sends each result the entry hands it to that ViewModel.
 * The entry stays until the sheet has slid away (dismissSheet's callback), so a result that arrives as the route pops
 * (the session appears before compose-auth reports success) still reaches the ViewModel.
 */
interface NativeLoginScreen : NativeSheetScreen {
    fun onSignInReady(launcher: NativeSignInLauncher)

    fun onSignInResult(event: LoginUiEvent)

    fun dismissSheet(onDismissed: () -> Unit)
}
