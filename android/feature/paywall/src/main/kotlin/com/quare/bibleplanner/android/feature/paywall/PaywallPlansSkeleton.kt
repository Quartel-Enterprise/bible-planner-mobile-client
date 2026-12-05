package com.quare.bibleplanner.android.feature.paywall

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.skeleton.SkeletonBox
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
    // Why: one shimmer over the container sweeps both blocks in one animation.
    val containerModifier = modifier
        .shimmer()
        .clearAndSetSemantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }
    if (isSideBySide) {
        Row(
            modifier = containerModifier,
            horizontalArrangement = Arrangement.spacedBy(itemSpacing),
        ) {
            repeat(PLAN_COUNT) {
                SkeletonBox(
                    modifier = Modifier
                        .weight(1f)
                        .height(sideBySidePlanHeight),
                    shape = planShape,
                )
            }
        }
    } else {
        Column(
            modifier = containerModifier,
            verticalArrangement = Arrangement.spacedBy(itemSpacing),
        ) {
            repeat(PLAN_COUNT) {
                SkeletonBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(stackedPlanHeight),
                    shape = planShape,
                )
            }
        }
    }
}
