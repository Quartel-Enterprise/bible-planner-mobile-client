package com.quare.bibleplanner.nativeui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.feature.login.presentation.rememberNativeSignInLauncher
import com.quare.bibleplanner.ui.utils.sheet.SheetExitAnimationEffect
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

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
    val signInLauncher = rememberNativeSignInLauncher(onResult = screen::onSignInResult)
    LaunchedEffect(screen, signInLauncher) {
        screen.onSignInReady(signInLauncher)
    }
    /*
     * Why: the sheet scene keeps the entry, its sign-in states and the screen's ViewModel until the native sheet has
     * slid away, as it does for a Compose sheet. NativeSheetContent presents the sheet again if the route comes back.
     */
    SheetExitAnimationEffect(
        animateOut = {
            suspendCancellableCoroutine { continuation ->
                screen.dismissSheet {
                    if (continuation.isActive) continuation.resume(Unit)
                }
            }
        },
        animateBackIn = {},
    )
    NativeSheetContent(
        route = route,
        screen = screen,
        isNativeSheet = isNativeSheet,
    )
}
