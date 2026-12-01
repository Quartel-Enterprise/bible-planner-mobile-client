package com.quare.bibleplanner.ui.component.adaptive

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Why: a native UITabBar on iOS and Material's navigation bar (materialContent) elsewhere; the one seam over Calf for it.
@Composable
fun AppAdaptiveNavigationBar(
    iosItems: List<AppTabBarItem>,
    iosSelectedIndex: Int,
    iosOnItemSelected: (Int) -> Unit,
    iosSelectedItemColor: Color,
    materialContent: @Composable RowScope.() -> Unit,
) {
    PlatformNavigationBar(
        iosItems = iosItems,
        iosSelectedIndex = iosSelectedIndex,
        iosOnItemSelected = iosOnItemSelected,
        iosSelectedItemColor = iosSelectedItemColor,
        materialContent = materialContent,
    )
}

@Composable
internal expect fun PlatformNavigationBar(
    iosItems: List<AppTabBarItem>,
    iosSelectedIndex: Int,
    iosOnItemSelected: (Int) -> Unit,
    iosSelectedItemColor: Color,
    materialContent: @Composable RowScope.() -> Unit,
)
