package com.quare.bibleplanner.ui.component.shimmer

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.valentinilk.shimmer.ShimmerBounds
import com.valentinilk.shimmer.rememberShimmer
import com.valentinilk.shimmer.shimmer as valentinilkShimmer

@Composable
actual fun Modifier.shimmer(): Modifier {
    val shimmer = rememberShimmer(shimmerBounds = ShimmerBounds.Window)
    return valentinilkShimmer(customShimmer = shimmer)
}
