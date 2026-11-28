package com.quare.bibleplanner.nativeui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitInteropInteractionMode
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitViewController
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

/*
 * Why: the screen lives in the entry's ViewModelStore, like the ViewModel its Compose version would get, so switching
 * tabs keeps the SwiftUI screen and its ViewModel instead of building both again.
 */
@Composable
internal fun NativeScreenContent(
    key: String,
    createScreen: () -> NativeScreen,
    modifier: Modifier = Modifier,
) {
    NativeScreenContent(
        screen = rememberNativeScreen(
            key = key,
            createScreen = createScreen,
        ),
        modifier = modifier,
    )
}

// Why: an entry that also talks to its screen (the day's wide layout) keeps it from here and hosts it below.
@Composable
internal fun <S : NativeScreen> rememberNativeScreen(
    key: String,
    createScreen: () -> S,
): S = viewModel(key = key) { NativeScreenOwner(createScreen()) }.screen

@Composable
internal fun NativeScreenContent(
    screen: NativeScreen,
    modifier: Modifier = Modifier,
) {
    UIKitViewController(
        factory = { screen.viewController },
        modifier = modifier,
        properties = UIKitInteropProperties(
            // Why: the SwiftUI list owns every touch; cooperative mode would delay taps to let Compose scroll.
            interactionMode = UIKitInteropInteractionMode.NonCooperative,
            // Why: off by default, which hides the whole native screen from VoiceOver.
            isNativeAccessibilityEnabled = true,
        ),
    )
}

private class NativeScreenOwner<S : NativeScreen>(
    val screen: S,
) : ViewModel() {
    override fun onCleared() {
        screen.dispose()
    }
}
