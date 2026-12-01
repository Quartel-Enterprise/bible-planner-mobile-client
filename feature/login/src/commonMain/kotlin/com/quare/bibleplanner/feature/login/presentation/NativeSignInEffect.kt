package com.quare.bibleplanner.feature.login.presentation

import androidx.compose.runtime.Composable
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent

/*
 * Why: while composed, makes the native Google and Apple sign-in startable by the ViewModel (NativeSignInFlows) and
 * reports each outcome as a SocialAuthResult. Only Android and iOS sign in natively; elsewhere it does nothing.
 * The login sheet composes it, and so does the iOS entry that hosts the SwiftUI sheet.
 */
@Composable
expect fun NativeSignInEffect(onResult: (LoginUiEvent) -> Unit)
