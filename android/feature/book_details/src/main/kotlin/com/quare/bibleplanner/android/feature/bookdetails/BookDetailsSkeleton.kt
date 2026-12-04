package com.quare.bibleplanner.android.feature.bookdetails

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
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

private val skeletonShape = RoundedCornerShape(20.dp)
private val progressSkeletonHeight = 150.dp
private val synopsisSkeletonHeight = 140.dp
private val chaptersSkeletonHeight = 260.dp

// Why: the blocks stand where the progress card, the synopsis and the chapters will be, so the book doesn't jump in.
@Composable
internal fun BookDetailsSkeleton(modifier: Modifier = Modifier) {
    val shimmer = rememberShimmer(shimmerBounds = ShimmerBounds.Window)
    BoxWithConstraints(
        modifier = modifier
            .padding(16.dp)
            .clearAndSetSemantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
        contentAlignment = Alignment.TopCenter,
    ) {
        if (maxWidth > twoColumnsMinWidth) {
            Row(
                modifier = Modifier
                    .widthIn(max = contentMaxWidth)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    SkeletonBlockBox(
                        shimmer = shimmer,
                        height = progressSkeletonHeight,
                    )
                    SkeletonBlockBox(
                        shimmer = shimmer,
                        height = synopsisSkeletonHeight,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    SkeletonBlockBox(
                        shimmer = shimmer,
                        height = chaptersSkeletonHeight,
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                SkeletonBlockBox(
                    shimmer = shimmer,
                    height = progressSkeletonHeight,
                )
                SkeletonBlockBox(
                    shimmer = shimmer,
                    height = synopsisSkeletonHeight,
                )
                SkeletonBlockBox(
                    shimmer = shimmer,
                    height = chaptersSkeletonHeight,
                )
            }
        }
    }
}

@Composable
private fun SkeletonBlockBox(
    shimmer: Shimmer,
    height: Dp,
) {
    Box(
        modifier = Modifier
            .widthIn(max = contentMaxWidth)
            .fillMaxWidth()
            .height(height)
            .clip(skeletonShape)
            .shimmer(customShimmer = shimmer)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    )
}
