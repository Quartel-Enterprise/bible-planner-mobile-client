package com.quare.bibleplanner.android.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

// Why: the theme picker previews Material You's colors, which only the root's AppTheme receives.
val LocalDynamicColorScheme = staticCompositionLocalOf<@Composable (isDark: Boolean) -> ColorScheme?> {
    { null }
}
