package com.quare.bibleplanner.android.designsystem.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val rowShape = RoundedCornerShape(segmentedListInnerCorner)
private val groupShape = RoundedCornerShape(segmentedListOuterCorner)

/*
 * Why: a segmented list whose rows come and go (a line only shown when its data exists, a list that expands)
 * can't tell each row where it sits. Clipping the group rounds its outer corners instead, and every row keeps
 * the small inner corner.
 */
@Composable
fun SegmentedListColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(groupShape),
        verticalArrangement = Arrangement.spacedBy(segmentedListGap),
        content = content,
    )
}

/*
 * Why: on the page a row sits one step above the background (surfaceContainerLow); inside a sheet or a dialog,
 * which already is that step, the caller passes the next one so the row still reads as a surface.
 */
@Composable
fun SegmentedListRow(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    minHeight: Dp = 56.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val row: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .heightIn(min = minHeight)
                .padding(
                    horizontal = 16.dp,
                    vertical = 8.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
    if (onClick == null) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = rowShape,
            color = color,
            content = row,
        )
    } else {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = rowShape,
            color = color,
            content = row,
        )
    }
}
