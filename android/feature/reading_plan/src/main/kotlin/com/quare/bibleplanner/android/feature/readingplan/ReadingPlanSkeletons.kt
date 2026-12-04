package com.quare.bibleplanner.android.feature.readingplan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.createSegmentedListItemShape
import com.quare.bibleplanner.android.designsystem.list.segmentedListGap
import com.valentinilk.shimmer.Shimmer
import com.valentinilk.shimmer.shimmer

private const val HERO_PLACEHOLDER_ALPHA = 0.18f
private const val DAY_SKELETON_COUNT = 7
private val defaultSkeletonShape = RoundedCornerShape(8.dp)
private val pillShape = RoundedCornerShape(50)

@Composable
internal fun ReadingPlanHeroSkeleton(
    shimmer: Shimmer,
    modifier: Modifier = Modifier,
) {
    val placeholderColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = HERO_PLACEHOLDER_ALPHA)
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(28.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SkeletonBox(
                shimmer = shimmer,
                modifier = Modifier.width(110.dp).height(14.dp),
                color = placeholderColor,
            )
            Column(
                modifier = Modifier.padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SkeletonBox(
                    shimmer = shimmer,
                    modifier = Modifier.fillMaxWidth(0.85f).height(26.dp),
                    color = placeholderColor,
                )
                SkeletonBox(
                    shimmer = shimmer,
                    modifier = Modifier.fillMaxWidth(0.55f).height(26.dp),
                    color = placeholderColor,
                )
            }
            SkeletonBox(
                shimmer = shimmer,
                modifier = Modifier.width(120.dp).height(14.dp),
                color = placeholderColor,
            )
            SkeletonBox(
                shimmer = shimmer,
                modifier = Modifier.fillMaxWidth(0.7f).height(12.dp),
                color = placeholderColor,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SkeletonBox(
                    shimmer = shimmer,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = CircleShape,
                    color = placeholderColor,
                )
                SkeletonBox(
                    shimmer = shimmer,
                    modifier = Modifier.size(56.dp),
                    shape = CircleShape,
                    color = placeholderColor,
                )
            }
        }
    }
}

@Composable
internal fun ReadingPlanProgressSkeleton(
    shimmer: Shimmer,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SkeletonBox(
                    shimmer = shimmer,
                    modifier = Modifier.size(20.dp),
                    shape = CircleShape,
                )
                SkeletonBox(
                    shimmer = shimmer,
                    modifier = Modifier.width(120.dp).height(18.dp),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                SkeletonBox(
                    shimmer = shimmer,
                    modifier = Modifier.size(96.dp),
                    shape = CircleShape,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SkeletonBox(
                        shimmer = shimmer,
                        modifier = Modifier.fillMaxWidth(0.6f).height(18.dp),
                    )
                    SkeletonBox(
                        shimmer = shimmer,
                        modifier = Modifier.fillMaxWidth(0.4f).height(14.dp),
                    )
                    SkeletonBox(
                        shimmer = shimmer,
                        modifier = Modifier.width(120.dp).height(28.dp),
                        shape = pillShape,
                    )
                }
            }
            SkeletonBox(
                shimmer = shimmer,
                modifier = Modifier.fillMaxWidth(0.7f).height(14.dp),
            )
        }
    }
}

@Composable
internal fun ReadingPlanSectionHeaderSkeleton(shimmer: Shimmer) {
    SkeletonBox(
        shimmer = shimmer,
        modifier = Modifier
            .padding(
                start = 24.dp,
                end = 24.dp,
                top = 12.dp,
            ).width(90.dp)
            .height(12.dp),
    )
}

@Composable
internal fun ReadingPlanWeekSkeleton(
    shimmer: Shimmer,
    isCurrent: Boolean,
    modifier: Modifier = Modifier,
) {
    val rowCount = if (isCurrent) DAY_SKELETON_COUNT + 1 else 1
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(segmentedListGap),
    ) {
        WeekHeaderSkeleton(
            shimmer = shimmer,
            isCurrent = isCurrent,
            shape = createSegmentedListItemShape(
                index = 0,
                count = rowCount,
            ),
        )
        if (isCurrent) {
            repeat(DAY_SKELETON_COUNT) { index ->
                DaySkeletonRow(
                    shimmer = shimmer,
                    shape = createSegmentedListItemShape(
                        index = index + 1,
                        count = rowCount,
                    ),
                )
            }
        }
    }
}

@Composable
private fun WeekHeaderSkeleton(
    shimmer: Shimmer,
    isCurrent: Boolean,
    shape: Shape,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(
                horizontal = 16.dp,
                vertical = 12.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SkeletonBox(
                shimmer = shimmer,
                modifier = Modifier.width(80.dp).height(16.dp),
            )
            if (isCurrent) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SkeletonBox(
                        shimmer = shimmer,
                        modifier = Modifier.width(70.dp).height(12.dp),
                    )
                    SkeletonBox(
                        shimmer = shimmer,
                        modifier = Modifier.weight(1f).height(6.dp),
                        shape = pillShape,
                    )
                }
            } else {
                SkeletonBox(
                    shimmer = shimmer,
                    modifier = Modifier.fillMaxWidth(0.4f).height(12.dp),
                )
            }
        }
        SkeletonBox(
            shimmer = shimmer,
            modifier = Modifier.size(24.dp),
            shape = CircleShape,
        )
    }
}

@Composable
private fun DaySkeletonRow(
    shimmer: Shimmer,
    shape: Shape,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(
                    start = 16.dp,
                    end = 18.dp,
                    top = 12.dp,
                    bottom = 12.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                SkeletonBox(
                    shimmer = shimmer,
                    modifier = Modifier.width(22.dp).height(16.dp),
                )
                SkeletonBox(
                    shimmer = shimmer,
                    modifier = Modifier.width(18.dp).height(10.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SkeletonBox(
                    shimmer = shimmer,
                    modifier = Modifier.fillMaxWidth(0.45f).height(16.dp),
                )
                SkeletonBox(
                    shimmer = shimmer,
                    modifier = Modifier.fillMaxWidth(0.65f).height(12.dp),
                )
            }
            SkeletonBox(
                shimmer = shimmer,
                modifier = Modifier.size(28.dp),
                shape = CircleShape,
            )
            SkeletonBox(
                shimmer = shimmer,
                modifier = Modifier.width(8.dp).height(14.dp),
            )
        }
    }
}

@Composable
private fun SkeletonBox(
    shimmer: Shimmer,
    modifier: Modifier = Modifier,
    shape: Shape = defaultSkeletonShape,
    color: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .shimmer(customShimmer = shimmer)
            .background(color),
    )
}
