package com.quare.bibleplanner.ui.component.adaptive

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.mohamedrejeb.calf.ui.ExperimentalCalfUiApi
import com.mohamedrejeb.calf.ui.navigation.AdaptiveNavigationBar
import com.mohamedrejeb.calf.ui.navigation.UIKitTabBarConfiguration
import com.mohamedrejeb.calf.ui.navigation.UIKitUITabBarItem
import com.mohamedrejeb.calf.ui.uikit.UIKitImage

@OptIn(ExperimentalCalfUiApi::class)
@Composable
internal actual fun PlatformNavigationBar(
    iosItems: List<AppTabBarItem>,
    iosSelectedIndex: Int,
    iosOnItemSelected: (Int) -> Unit,
    iosSelectedItemColor: Color,
    materialContent: @Composable RowScope.() -> Unit,
) {
    val uiKitItems = remember(iosItems) { iosItems.map { item -> item.toUIKitUITabBarItem() } }
    AdaptiveNavigationBar(
        iosItems = uiKitItems,
        iosSelectedIndex = iosSelectedIndex,
        iosOnItemSelected = iosOnItemSelected,
        iosConfiguration = UIKitTabBarConfiguration(selectedItemColor = iosSelectedItemColor),
    ) {
        materialContent()
    }
}

private fun AppTabBarItem.toUIKitUITabBarItem(): UIKitUITabBarItem = UIKitUITabBarItem(
    title = title,
    image = UIKitImage.SystemName(symbolName),
    selectedImage = UIKitImage.SystemName(selectedSymbolName),
)
