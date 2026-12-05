package com.quare.bibleplanner.android.feature.daystudy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.skeleton.SkeletonBox
import com.quare.bibleplanner.android.designsystem.study.AiStudySkeletonCard
import com.quare.bibleplanner.android.designsystem.study.AiStudySkeletonColumn
import com.quare.bibleplanner.android.designsystem.study.AiStudySkeletonLabel
import com.quare.bibleplanner.android.designsystem.study.AiStudySkeletonTextColumn

private const val TAB_COUNT = 3
private val overviewLineFractions = listOf(1f, 0.94f, 0.72f)

// Why: the blocks stand where the tabs, the overview, the chapter cards and the takeaways of an open study will be.
@Composable
internal fun DayStudySkeleton(
    showHeader: Boolean,
    modifier: Modifier = Modifier,
) {
    AiStudySkeletonColumn(
        spacing = 16.dp,
        modifier = modifier,
    ) {
        // Why: beside the day the open study draws its own header, so its place is held too.
        if (showHeader) {
            AiStudySkeletonLabel(width = 180.dp)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            repeat(TAB_COUNT) {
                SkeletonBox(
                    modifier = Modifier
                        .weight(1f)
                        .height(20.dp),
                )
            }
        }
        AiStudySkeletonTextColumn(widthFractions = overviewLineFractions)
        AiStudySkeletonLabel(width = 110.dp)
        AiStudySkeletonCard(height = 132.dp)
        AiStudySkeletonCard(height = 56.dp)
        AiStudySkeletonCard(height = 150.dp)
    }
}
