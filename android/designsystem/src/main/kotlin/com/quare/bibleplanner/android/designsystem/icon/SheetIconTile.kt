package com.quare.bibleplanner.android.designsystem.icon

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Why: public so a loading skeleton draws the tile's block at the same size and shape, and nothing jumps.
val sheetIconTileSize = 64.dp
val sheetIconTileShape = RoundedCornerShape(20.dp)
private val iconSize = 32.dp

// Why: the tile is neutral with a primary glyph, so the sheet's one filled button keeps the accent.
@Composable
fun SheetIconTile(
    imageVector: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = sheetIconTileSize,
    shape: Shape = sheetIconTileShape,
    glyphSize: Dp = iconSize,
) {
    Box(
        modifier = modifier
            .size(size)
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            modifier = Modifier.size(glyphSize),
            imageVector = imageVector,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}
