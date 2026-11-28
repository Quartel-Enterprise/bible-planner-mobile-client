package com.quare.bibleplanner.nativeui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.feature.login.presentation.rememberNativeLoginSignIn

// Why: the sheet's sign-in states live in this entry's composition, which stays while the route is on the stack.
@Composable
internal fun NativeLoginContent(
    route: NavKey,
    createScreen: () -> NativeLoginScreen,
    isNativeSheet: (NavKey) -> Boolean,
) {
    val screen = rememberNativeScreen(
        key = NATIVE_SHEET_KEY,
        createScreen = createScreen,
    )
    val signIn = rememberNativeLoginSignIn(onResult = screen::onSignInResult)
    LaunchedEffect(screen, signIn) {
        screen.onSignInReady(signIn)
    }
    NativeSheetContent(
        route = route,
        screen = screen,
        isNativeSheet = isNativeSheet,
    )
}
