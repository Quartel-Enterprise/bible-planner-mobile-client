package com.quare.bibleplanner.ui.component

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import bibleplanner.ui.component.generated.resources.Res
import bibleplanner.ui.component.generated.resources.selected
import com.quare.bibleplanner.ui.icons.AppIcon
import com.quare.bibleplanner.ui.icons.Icon
import org.jetbrains.compose.resources.stringResource

private val anchorSpacing = 8.dp

@Composable
fun BoxScope.AppDropdownMenu(
    isExpanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<AppDropdownMenuItem>,
) {
    PlatformDropdownMenu(
        isExpanded = isExpanded,
        onDismissRequest = onDismissRequest,
        items = items,
        offset = DpOffset(
            x = 0.dp,
            y = anchorSpacing,
        ),
    ) {
        items.forEach { item ->
            MaterialDropdownMenuItem(item)
        }
    }
}

// Why: a native UIMenu on iOS and Material's menu (materialContent) elsewhere; the one seam over Calf for it.
@Composable
internal expect fun BoxScope.PlatformDropdownMenu(
    isExpanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<AppDropdownMenuItem>,
    offset: DpOffset,
    materialContent: @Composable ColumnScope.() -> Unit,
)

@Composable
private fun MaterialDropdownMenuItem(item: AppDropdownMenuItem) {
    val contentColor = if (item.isDestructive) {
        MaterialTheme.colorScheme.error
    } else {
        LocalContentColor.current
    }
    DropdownMenuItem(
        text = {
            Text(
                text = item.title,
                color = contentColor,
            )
        },
        onClick = item.onClick,
        leadingIcon = item.icon?.let { icon ->
            {
                Icon(
                    icon = icon,
                    contentDescription = null,
                    tint = contentColor,
                )
            }
        },
        trailingIcon = if (item.isSelected) {
            {
                Icon(
                    icon = AppIcon.Check,
                    contentDescription = stringResource(Res.string.selected),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        } else {
            null
        },
    )
}
