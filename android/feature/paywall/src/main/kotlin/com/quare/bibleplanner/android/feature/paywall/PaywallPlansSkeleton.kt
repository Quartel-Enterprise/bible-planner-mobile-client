package com.quare.bibleplanner.android.feature.paywall

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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

private const val PLAN_COUNT = 2
private val planShape = RoundedCornerShape(20.dp)
private val stackedPlanHeight = 76.dp
private val sideBySidePlanHeight = 104.dp

// Why: two blocks stand where the plans will be while the store answers, so the page doesn't jump when they arrive.
@Composable
internal fun PaywallPlansSkeleton(
    isSideBySide: Boolean,
    itemSpacing: Dp,
    modifier: Modifier = Modifier,
) {
    val shimmer = rememberShimmer(shimmerBounds = ShimmerBounds.Window)
    val semanticsModifier = modifier.clearAndSetSemantics {
        progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
    }
    if (isSideBySide) {
        Row(
            modifier = semanticsModifier,
            horizontalArrangement = Arrangement.spacedBy(itemSpacing),
        ) {
            repeat(PLAN_COUNT) {
                PlanSkeletonBox(
                    shimmer = shimmer,
                    modifier = Modifier
                        .weight(1f)
                        .height(sideBySidePlanHeight),
                )
            }
        }
    } else {
        Column(
            modifier = semanticsModifier,
            verticalArrangement = Arrangement.spacedBy(itemSpacing),
        ) {
            repeat(PLAN_COUNT) {
                PlanSkeletonBox(
                    shimmer = shimmer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(stackedPlanHeight),
                )
            }
        }
    }
}

@Composable
private fun PlanSkeletonBox(
    shimmer: Shimmer,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(planShape)
            .shimmer(customShimmer = shimmer)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    )
}
