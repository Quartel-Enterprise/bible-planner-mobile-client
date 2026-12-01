package com.quare.bibleplanner.ui.component

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpOffset
import com.mohamedrejeb.calf.ui.ExperimentalCalfUiApi
import com.mohamedrejeb.calf.ui.dropdown.AdaptiveDropDown
import com.mohamedrejeb.calf.ui.dropdown.AdaptiveDropDownItem
import com.mohamedrejeb.calf.ui.uikit.UIKitImage
import com.quare.bibleplanner.ui.icons.AppIcon

@OptIn(ExperimentalCalfUiApi::class)
@Composable
internal actual fun BoxScope.PlatformDropdownMenu(
    isExpanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<AppDropdownMenuItem>,
    offset: DpOffset,
    materialContent: @Composable ColumnScope.() -> Unit,
) {
    AdaptiveDropDown(
        expanded = isExpanded,
        onDismissRequest = onDismissRequest,
        iosItems = items.map { item -> item.toAdaptiveDropDownItem() },
        offset = offset,
    ) {
        materialContent()
    }
}

private fun AppDropdownMenuItem.toAdaptiveDropDownItem(): AdaptiveDropDownItem {
    val symbolName = if (isSelected) AppIcon.Check.sfSymbol else icon?.sfSymbol
    return AdaptiveDropDownItem(
        title = title,
        iosIcon = symbolName?.let(UIKitImage::SystemName),
        isDestructive = isDestructive,
        onClick = onClick,
    )
}
