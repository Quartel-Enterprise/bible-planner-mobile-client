package com.quare.bibleplanner.feature.login.presentation

import androidx.compose.runtime.Composable
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent

@Composable
actual fun rememberNativeSignInLauncher(onResult: (LoginUiEvent) -> Unit): NativeSignInLauncher =
    NativeSignInLauncher { }
