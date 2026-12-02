package com.quare.bibleplanner.android.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import com.quare.bibleplanner.android.designsystem.theme.color.darkScheme
import com.quare.bibleplanner.android.designsystem.theme.color.highContrastDarkColorScheme
import com.quare.bibleplanner.android.designsystem.theme.color.highContrastLightColorScheme
import com.quare.bibleplanner.android.designsystem.theme.color.lightScheme
import com.quare.bibleplanner.android.designsystem.theme.color.mediumContrastDarkColorScheme
import com.quare.bibleplanner.android.designsystem.theme.color.mediumContrastLightColorScheme
import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme

/*
 * Why: the native root's colors, a copy of :ui:theme's AppTheme. The theme comes in as a parameter, since no native
 * screen reads it, and getSpecificColors carries Material You's colors when the user picked them.
 */
@Composable
fun AppTheme(
    theme: Theme,
    contrastType: ContrastType,
    getSpecificColors: @Composable (isDarkTheme: Boolean) -> ColorScheme? = { null },
    onThemeResolved: (isDarkTheme: Boolean) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val isDarkTheme = when (theme) {
        Theme.LIGHT -> false
        Theme.DARK -> true
        Theme.SYSTEM -> isSystemInDarkTheme()
    }
    SideEffect { onThemeResolved(isDarkTheme) }
    CompositionLocalProvider(LocalDynamicColorScheme provides getSpecificColors) {
        MaterialTheme(
            colorScheme = getSpecificColors(isDarkTheme) ?: getColorScheme(
                isDarkTheme = isDarkTheme,
                contrastType = contrastType,
            ),
            content = content,
        )
    }
}

private fun getColorScheme(
    isDarkTheme: Boolean,
    contrastType: ContrastType,
): ColorScheme = when (contrastType) {
    ContrastType.Standard -> if (isDarkTheme) darkScheme else lightScheme
    ContrastType.Medium -> if (isDarkTheme) mediumContrastDarkColorScheme else mediumContrastLightColorScheme
    ContrastType.High -> if (isDarkTheme) highContrastDarkColorScheme else highContrastLightColorScheme
}
