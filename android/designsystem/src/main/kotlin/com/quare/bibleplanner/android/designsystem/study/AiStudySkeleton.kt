package com.quare.bibleplanner.android.designsystem.study

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.valentinilk.shimmer.ShimmerBounds
import com.valentinilk.shimmer.rememberShimmer
import com.valentinilk.shimmer.shimmer

private val skeletonMaxWidth = 680.dp
private val lineHeight = 14.dp
private val labelHeight = 12.dp
private val cardShape = RoundedCornerShape(16.dp)

/*
 * Why: a study that is loading shows blocks where its text and cards will be, instead of a lone spinner, so the
 * screen doesn't jump when the study arrives. The day and chapter studies each lay out their own blocks in here.
 */
@Composable
fun AiStudySkeletonColumn(
    spacing: Dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = skeletonMaxWidth)
                .fillMaxWidth()
                .padding(
                    start = 20.dp,
                    top = 12.dp,
                    end = 20.dp,
                ).clearAndSetSemantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
            verticalArrangement = Arrangement.spacedBy(spacing),
            content = content,
        )
    }
}

@Composable
fun AiStudySkeletonTextColumn(
    widthFractions: List<Float>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        widthFractions.forEach { fraction ->
            AiStudySkeletonBox(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(lineHeight),
            )
        }
    }
}

@Composable
fun AiStudySkeletonLabel(
    width: Dp,
    modifier: Modifier = Modifier,
) {
    AiStudySkeletonBox(
        modifier = modifier
            .widthIn(max = width)
            .fillMaxWidth()
            .height(labelHeight),
    )
}

@Composable
fun AiStudySkeletonCard(
    height: Dp,
    modifier: Modifier = Modifier,
) {
    AiStudySkeletonBox(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = cardShape,
    )
}

@Composable
fun AiStudySkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
) {
    // Why: window bounds sweep every block of the screen in one pass instead of one pass per block.
    val shimmer = rememberShimmer(shimmerBounds = ShimmerBounds.Window)
    Box(
        modifier = modifier
            .clip(shape)
            .shimmer(customShimmer = shimmer)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    )
}
