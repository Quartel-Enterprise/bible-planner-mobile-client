package com.quare.bibleplanner.android.feature.chapterstudy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.study.AiStudySkeletonBox
import com.quare.bibleplanner.android.designsystem.study.AiStudySkeletonCard
import com.quare.bibleplanner.android.designsystem.study.AiStudySkeletonColumn
import com.quare.bibleplanner.android.designsystem.study.AiStudySkeletonLabel
import com.quare.bibleplanner.android.designsystem.study.AiStudySkeletonTextColumn

private val summaryLineFractions = listOf(1f, 0.95f, 0.7f)
private val contextLineFractions = listOf(1f, 0.88f, 0.96f, 0.54f)
private val chipWidths = listOf(84.dp, 92.dp, 76.dp, 64.dp, 110.dp)
private val blockSpacing = Arrangement.spacedBy(10.dp)

// Why: the blocks stand where the summary, the context, the outline card and the name chips of the study will be.
@Composable
internal fun ChapterStudySkeleton(modifier: Modifier = Modifier) {
    AiStudySkeletonColumn(
        spacing = 22.dp,
        modifier = modifier,
    ) {
        Column(verticalArrangement = blockSpacing) {
            AiStudySkeletonLabel(width = 90.dp)
            AiStudySkeletonTextColumn(widthFractions = summaryLineFractions)
        }
        Column(verticalArrangement = blockSpacing) {
            AiStudySkeletonLabel(width = 90.dp)
            AiStudySkeletonTextColumn(widthFractions = contextLineFractions)
        }
        Column(verticalArrangement = blockSpacing) {
            AiStudySkeletonLabel(width = 110.dp)
            AiStudySkeletonCard(height = 196.dp)
        }
        Column(verticalArrangement = blockSpacing) {
            AiStudySkeletonLabel(width = 170.dp)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                chipWidths.forEach { chipWidth ->
                    AiStudySkeletonBox(
                        modifier = Modifier
                            .width(chipWidth)
                            .height(32.dp),
                    )
                }
            }
        }
    }
}
