package com.quare.bibleplanner.android.feature.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private val labelIconSize = 16.dp
private val labelShape = RoundedCornerShape(18.dp)

// Why: the context only informs, so both labels are the same neutral pill and leave the accent to the send button.
@Composable
internal fun ChatContextChip(
    contextLabel: String,
    modifier: Modifier = Modifier,
) {
    ChatContextLabelRow(
        icon = Icons.Rounded.Bolt,
        text = stringResource(R.string.chat_context_chip, contextLabel),
        maxLines = 1,
        modifier = modifier,
    )
}

@Composable
internal fun ChatContextPill(
    contextLabel: String?,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth()) {
        ChatContextLabelRow(
            icon = if (contextLabel != null) Icons.Rounded.Bolt else Icons.Rounded.AutoStories,
            text = contextLabel
                ?.let { stringResource(R.string.chat_context_loaded, it) }
                ?: stringResource(R.string.chat_context_empty),
            maxLines = Int.MAX_VALUE,
        )
    }
}

@Composable
private fun ChatContextLabelRow(
    icon: ImageVector,
    text: String,
    maxLines: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = labelShape,
            ).padding(
                horizontal = 12.dp,
                vertical = 6.dp,
            ),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(labelIconSize),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
