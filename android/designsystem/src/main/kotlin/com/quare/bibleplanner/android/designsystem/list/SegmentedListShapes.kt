package com.quare.bibleplanner.android.designsystem.list

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/*
 * Why: a Material 3 Expressive segmented list draws every row as its own surface, a hair apart, and rounds only the
 * outer corners of the group, so the rows read as one block without dividers.
 */
val segmentedListGap = 2.dp
val segmentedListOuterCorner = 20.dp
val segmentedListInnerCorner = 6.dp

fun createSegmentedListItemShape(
    index: Int,
    count: Int,
): Shape {
    val top = if (index == 0) segmentedListOuterCorner else segmentedListInnerCorner
    val bottom = if (index == count - 1) segmentedListOuterCorner else segmentedListInnerCorner
    return RoundedCornerShape(
        topStart = top,
        topEnd = top,
        bottomEnd = bottom,
        bottomStart = bottom,
    )
}
