package com.quare.bibleplanner

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable

/*
 * Why: the app's root, drawn natively from the android modules, which :shared can't depend on, so :androidApp binds
 * it in Koin. MainActivity draws it in place of AppRoot; the shared end-to-end flows, whose Koin graph doesn't bind
 * it, keep driving AppRoot. getSpecificColors and onThemeResolved are AppRoot's: Material You's colors and the theme
 * the status bar follows.
 */
fun interface NativeAppRoot {
    @Composable
    fun Content(
        getSpecificColors: @Composable (isAppInDarkTheme: Boolean) -> ColorScheme?,
        onThemeResolved: (isAppInDarkTheme: Boolean) -> Unit,
    )
}
