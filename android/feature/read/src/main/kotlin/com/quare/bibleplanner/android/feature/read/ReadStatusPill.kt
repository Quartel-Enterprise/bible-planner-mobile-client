package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private val pillHeight = 56.dp
private val compactPillHeight = 40.dp
private val iconSize = 18.dp

/*
 * Why: marking the chapter as read is the reader's one filled action. Once read it steps back to a tonal
 * surface: the state still shows, but nothing on the screen asks for a tap anymore.
 */
@Composable
internal fun ReadStatusPill(
    isRead: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
    shape: Shape = RoundedCornerShape(percent = 50),
) {
    Button(
        modifier = modifier.heightIn(min = if (isCompact) compactPillHeight else pillHeight),
        onClick = onClick,
        shape = shape,
        colors = if (isRead) {
            ButtonDefaults.filledTonalButtonColors()
        } else {
            ButtonDefaults.buttonColors()
        },
        contentPadding = PaddingValues(
            horizontal = if (isCompact) 16.dp else 22.dp,
            vertical = 8.dp,
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                modifier = Modifier.size(iconSize),
                imageVector = if (isRead) Icons.Rounded.Check else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
            )
            Text(
                text = stringResource(if (isRead) R.string.read_status_read else R.string.read_mark_as_read),
                style = MaterialTheme.typography.labelLarge,
                // Why: beside the toolbar on a narrow phone the label needs a second line; the compact pill never does.
                maxLines = if (isCompact) 1 else 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
