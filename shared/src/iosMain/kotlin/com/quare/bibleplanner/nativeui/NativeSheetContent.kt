package com.quare.bibleplanner.nativeui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.uikit.LocalUIViewController
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import org.koin.compose.koinInject

internal const val NATIVE_SHEET_KEY = "native_sheet_screen"

/*
 * Why: the entry draws nothing in Compose; its screen lives in the entry's ViewModelStore like any native screen, and
 * is presented only while no Compose route is above it. A Compose sheet or dialog opened from it (deleting a Bible
 * version) would otherwise show behind the UIKit sheet, so the sheet steps aside and comes back when that route is
 * popped.
 */
@Composable
internal fun NativeSheetContent(
    route: NavKey,
    createScreen: () -> NativeSheetScreen,
    isNativeSheet: (NavKey) -> Boolean,
) {
    NativeSheetContent(
        route = route,
        screen = rememberNativeScreen(
            key = NATIVE_SHEET_KEY,
            createScreen = createScreen,
        ),
        isNativeSheet = isNativeSheet,
    )
}

// Why: an entry that also talks to its sheet (the login's sign-in states) keeps it from here and presents it below.
@Composable
internal fun NativeSheetContent(
    route: NavKey,
    screen: NativeSheetScreen,
    isNativeSheet: (NavKey) -> Boolean,
) {
    if (screen is NativeWideLayoutAware) {
        WideLayoutEffect(screen)
    }
    val host = LocalUIViewController.current
    val backStack = koinInject<AppBackStack>()
    val navigator = koinInject<Navigator>()
    val routes by backStack.entries.collectAsState()
    val isShown = routes.isShownOnTop(
        route = route,
        isNativeSheet = isNativeSheet,
    )
    DisposableEffect(screen, host, isShown) {
        if (isShown) {
            screen.present(
                host = host,
                popRoute = { navigator.navigateBackFrom(route) },
            )
        }
        onDispose { screen.dismissSheet() }
    }
}

// Why: native sheets stack on one another, so only a Compose route above this one hides it.
internal fun List<NavKey>.isShownOnTop(
    route: NavKey,
    isNativeSheet: (NavKey) -> Boolean,
): Boolean {
    val index = lastIndexOf(route)
    return index >= 0 && drop(index + 1).all(isNativeSheet)
}
