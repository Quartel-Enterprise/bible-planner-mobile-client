package com.quare.bibleplanner.android.feature.books

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.valentinilk.shimmer.Shimmer
import com.valentinilk.shimmer.ShimmerBounds
import com.valentinilk.shimmer.rememberShimmer
import com.valentinilk.shimmer.shimmer

private val skeletonMaxWidth = 800.dp
private val blockShape = RoundedCornerShape(20.dp)
private val titleShape = RoundedCornerShape(6.dp)
private val toggleRowHeight = 40.dp
private val titleHeight = 12.dp
private val firstGroupTitleWidth = 96.dp
private val secondGroupTitleWidth = 128.dp
private val firstGroupHeight = 330.dp
private val secondGroupHeight = 300.dp

// Why: the blocks stand roughly where the testament row and the first groups will be, instead of a lone spinner.
@Composable
internal fun BooksSkeleton(modifier: Modifier = Modifier) {
    val shimmer = rememberShimmer(shimmerBounds = ShimmerBounds.Window)
    Column(
        modifier = modifier
            .widthIn(max = skeletonMaxWidth)
            .fillMaxWidth()
            .padding(
                start = 16.dp,
                top = 4.dp,
                end = 16.dp,
            ).clearAndSetSemantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SkeletonBlockBox(
            shimmer = shimmer,
            height = toggleRowHeight,
        )
        SkeletonTitleBox(
            shimmer = shimmer,
            width = firstGroupTitleWidth,
        )
        SkeletonBlockBox(
            shimmer = shimmer,
            height = firstGroupHeight,
        )
        SkeletonTitleBox(
            shimmer = shimmer,
            width = secondGroupTitleWidth,
        )
        SkeletonBlockBox(
            shimmer = shimmer,
            height = secondGroupHeight,
        )
    }
}

@Composable
private fun SkeletonBlockBox(
    shimmer: Shimmer,
    height: Dp,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(blockShape)
            .shimmer(customShimmer = shimmer)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    )
}

@Composable
private fun SkeletonTitleBox(
    shimmer: Shimmer,
    width: Dp,
) {
    Box(
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .width(width)
            .height(titleHeight)
            .clip(titleShape)
            .shimmer(customShimmer = shimmer)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}
