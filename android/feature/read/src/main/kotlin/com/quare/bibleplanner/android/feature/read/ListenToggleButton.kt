package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

private val buttonSize = 48.dp
private val iconSize = 22.dp

// Why: a plain icon like its neighbours in the bar; while its chapter is in the player, primary marks it as on.
@Composable
internal fun ListenToggleButton(
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        modifier = modifier.size(buttonSize),
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Icon(
            modifier = Modifier.size(iconSize),
            imageVector = if (isActive && isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.Headphones,
            contentDescription = stringResource(
                if (isActive) R.string.read_listening_open_player else R.string.read_listening_listen,
            ),
        )
    }
}
