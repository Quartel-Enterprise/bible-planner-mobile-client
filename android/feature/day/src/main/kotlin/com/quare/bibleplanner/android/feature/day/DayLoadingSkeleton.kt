package com.quare.bibleplanner.android.feature.day

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.segmentedListOuterCorner

private const val PANE_LINE_COUNT = 4
private const val PANE_LAST_LINE_FRACTION = 0.5f
private const val READING_WEIGHT = 2f
private const val STUDY_WEIGHT = 3f
private const val PULSE_MILLIS = 900
private const val PULSE_MIN_ALPHA = 0.4f
private val portraitContentMaxWidth = 560.dp
private val passagesSkeletonHeight = 140.dp
private val dateSkeletonHeight = 64.dp
private val notesSkeletonHeight = 120.dp

@Composable
internal fun DayLoadingSkeleton(
    isWide: Boolean,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pulse = rememberDaySkeletonPulse()
    if (isWide) {
        WideSkeleton(
            pulse = pulse,
            onBackClick = onBackClick,
            modifier = modifier,
        )
    } else {
        NarrowSkeleton(
            pulse = pulse,
            modifier = modifier,
        )
    }
}

@Composable
private fun NarrowSkeleton(
    pulse: () -> Float,
    modifier: Modifier,
) {
    // Why: the same padding outside the width cap as the loaded list, so the blocks don't change width on load.
    Box(
        modifier = modifier.padding(
            start = 16.dp,
            end = 16.dp,
            top = 4.dp,
        ),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = portraitContentMaxWidth)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(daySectionGap),
        ) {
            BlockSkeleton(
                pulse = pulse,
                height = dayStudyCardSkeletonHeight,
            )
            BlockSkeleton(
                pulse = pulse,
                height = dayActionButtonMinHeight,
            )
            BlockSkeleton(
                pulse = pulse,
                height = passagesSkeletonHeight,
            )
            BlockSkeleton(
                pulse = pulse,
                height = dateSkeletonHeight,
            )
            BlockSkeleton(
                pulse = pulse,
                height = notesSkeletonHeight,
            )
        }
    }
}

// Why: the day study panel opens beside the day only once it loads, so its place is held meanwhile.
@Composable
private fun WideSkeleton(
    pulse: () -> Float,
    onBackClick: () -> Unit,
    modifier: Modifier,
) {
    Row(modifier = modifier) {
        SkeletonPane(weight = READING_WEIGHT) {
            Column(
                modifier = Modifier
                    .widthIn(max = wideReadingMaxWidth)
                    .fillMaxWidth()
                    .fillMaxHeight(),
            ) {
                DayWideHeader(onBackClick = onBackClick) {
                    DayHeaderTitleSkeleton(pulse = pulse)
                }
                Column(
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(daySectionGap),
                ) {
                    BlockSkeleton(
                        pulse = pulse,
                        height = passagesSkeletonHeight,
                    )
                    BlockSkeleton(
                        pulse = pulse,
                        height = dayActionButtonMinHeight,
                    )
                    BlockSkeleton(
                        pulse = pulse,
                        height = dayActionButtonMinHeight,
                    )
                    BlockSkeleton(
                        pulse = pulse,
                        height = notesSkeletonHeight,
                    )
                }
            }
        }
        VerticalDivider()
        SkeletonPane(weight = STUDY_WEIGHT) {
            Column(
                modifier = Modifier
                    .widthIn(max = wideReadingMaxWidth)
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StudyPaneSkeleton(pulse = pulse)
            }
        }
    }
}

@Composable
private fun RowScope.SkeletonPane(
    weight: Float,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(weight)
            .fillMaxHeight(),
        contentAlignment = Alignment.TopCenter,
    ) {
        content()
    }
}

// Why: each block stands for one group of the loaded day, as a single surface with the segmented list's corners.
@Composable
private fun BlockSkeleton(
    pulse: () -> Float,
    height: Dp,
) {
    DaySkeletonBox(
        pulse = pulse,
        modifier = Modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(segmentedListOuterCorner),
    )
}

@Composable
private fun StudyPaneSkeleton(pulse: () -> Float) {
    DaySkeletonBox(
        pulse = pulse,
        modifier = Modifier
            .width(160.dp)
            .height(24.dp),
    )
    DaySkeletonBox(
        pulse = pulse,
        modifier = Modifier
            .width(100.dp)
            .height(16.dp),
    )
    DaySkeletonBox(
        pulse = pulse,
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp),
        shape = RoundedCornerShape(8.dp),
    )
    repeat(PANE_LINE_COUNT) {
        DaySkeletonBox(
            pulse = pulse,
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp),
        )
    }
    DaySkeletonBox(
        pulse = pulse,
        modifier = Modifier
            .fillMaxWidth(PANE_LAST_LINE_FRACTION)
            .height(14.dp),
    )
}

@Composable
internal fun DaySkeletonBox(
    pulse: () -> Float,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(4.dp),
) {
    Box(
        modifier = modifier
            .graphicsLayer { alpha = pulse() }
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = shape,
            ),
    )
}

// Why: one transition drives every box of a skeleton, instead of one animation per box drawing the same pulse.
@Composable
internal fun rememberDaySkeletonPulse(): () -> Float {
    val pulse = rememberInfiniteTransition(label = "day_skeleton").animateFloat(
        initialValue = 1f,
        targetValue = PULSE_MIN_ALPHA,
        animationSpec = infiniteRepeatable(
            animation = tween(PULSE_MILLIS),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "day_skeleton_alpha",
    )
    return remember(pulse) { { pulse.value } }
}
