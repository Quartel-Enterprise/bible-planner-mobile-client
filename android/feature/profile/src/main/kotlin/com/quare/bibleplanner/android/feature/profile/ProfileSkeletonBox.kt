package com.quare.bibleplanner.android.feature.profile

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.skeleton.SkeletonBox
import com.valentinilk.shimmer.ShimmerBounds
import com.valentinilk.shimmer.rememberShimmer
import com.valentinilk.shimmer.shimmer

@Composable
internal fun ProfileSkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
) {
    // Why: window bounds keep every skeleton on screen in one sweep, as the shared screen's shimmer does.
    val shimmer = rememberShimmer(shimmerBounds = ShimmerBounds.Window)
    SkeletonBox(
        modifier = modifier.shimmer(customShimmer = shimmer),
        shape = shape,
    )
}
