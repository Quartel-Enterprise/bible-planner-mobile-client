package com.quare.bibleplanner.android.designsystem.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.SegmentedListDefaults
import com.quare.bibleplanner.android.designsystem.list.segmentedListOuterCorner

private const val BLOCKED_ALPHA = 0.55f

/*
 * Why: one switch row for every sheet, its own surface one step above the sheet. The whole row is the switch,
 * except in two cases. A blocked row stays tappable instead of disabled, so the tap can explain why it is blocked.
 * A row with a button after its title can't be one target, so there only the Switch toggles and it carries the
 * title as its label; the button brings its own height, so that row has no vertical padding. A row can't be both.
 */
@Composable
fun SheetSwitchRow(
    title: String,
    subtitle: String?,
    isChecked: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 64.dp,
    onBlockedClick: (() -> Unit)? = null,
    titleAccessory: (@Composable () -> Unit)? = null,
) {
    require(onBlockedClick == null || titleAccessory == null) { "A blocked row can't have a title accessory" }
    val isBlocked = onBlockedClick != null
    val interaction = when {
        onBlockedClick != null -> Modifier.clickable(
            role = Role.Switch,
            onClick = onBlockedClick,
        )

        titleAccessory != null -> Modifier

        else -> Modifier.toggleable(
            value = isChecked,
            role = Role.Switch,
            onValueChange = onToggle,
        )
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(segmentedListOuterCorner))
            .background(SegmentedListDefaults.sheetRowColor)
            .then(interaction)
            .heightIn(min = minHeight)
            .padding(
                horizontal = 16.dp,
                vertical = if (titleAccessory == null) 8.dp else 0.dp,
            ).alpha(if (isBlocked) BLOCKED_ALPHA else 1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    modifier = Modifier.weight(
                        weight = 1f,
                        fill = false,
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                titleAccessory?.invoke()
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (titleAccessory != null) {
            Switch(
                checked = isChecked,
                onCheckedChange = onToggle,
                modifier = Modifier.semantics { contentDescription = title },
            )
        } else {
            Switch(
                checked = isChecked && !isBlocked,
                onCheckedChange = null,
                enabled = !isBlocked,
            )
        }
    }
}
