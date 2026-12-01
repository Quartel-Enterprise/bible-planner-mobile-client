package com.quare.bibleplanner.feature.login.presentation

import androidx.compose.runtime.Composable
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent

// Why: the desktop and the web sign in through the browser (JvmSignInStarter, WebSignInStarter), with no native flow.
@Composable
actual fun NativeSignInEffect(onResult: (LoginUiEvent) -> Unit) {
}
