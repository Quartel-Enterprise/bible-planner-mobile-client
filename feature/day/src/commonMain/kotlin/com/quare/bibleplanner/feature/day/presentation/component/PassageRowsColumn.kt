package com.quare.bibleplanner.feature.day.presentation.component

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.feature.day.presentation.mapper.toDayPassageRows
import com.quare.bibleplanner.feature.day.presentation.model.DayPassageRow
import com.quare.bibleplanner.feature.day.presentation.model.DayUiEvent

@Composable
internal fun PassageRowsColumn(
    sharedTransitionScope: SharedTransitionScope,
    animatedContentScope: AnimatedContentScope,
    passages: List<PassageModel>,
    chapterReadStatus: Map<Pair<Int, Int>, Boolean>,
    itemStartPadding: Dp,
    onEvent: (DayUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val itemModifier = Modifier
        .fillMaxWidth()
        .padding(start = itemStartPadding)
        .padding(vertical = 8.dp)
    val rows = remember(passages, chapterReadStatus) { passages.toDayPassageRows(chapterReadStatus) }
    Column(modifier = modifier) {
        rows.forEachIndexed { index, row ->
            PassageRow(
                sharedTransitionScope = sharedTransitionScope,
                animatedContentScope = animatedContentScope,
                contentModifier = itemModifier,
                row = row,
                onEvent = onEvent,
            )
            if (index < rows.lastIndex) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }
        }
    }
}

@Composable
private fun PassageRow(
    sharedTransitionScope: SharedTransitionScope,
    animatedContentScope: AnimatedContentScope,
    row: DayPassageRow,
    // Why: the padding goes on the chapter item, inside the clickable row, so the ripple spans the whole width.
    contentModifier: Modifier,
    onEvent: (DayUiEvent) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEvent(DayUiEvent.OnChapterClick(row.clickStrategy)) },
    ) {
        ChapterItemComponent(
            sharedTransitionScope = sharedTransitionScope,
            animatedContentScope = animatedContentScope,
            modifier = contentModifier,
            bookName = row.passage.bookId.getBookName(),
            chapterPlanModel = row.chapter,
            isRead = row.isRead,
            onToggle = { onEvent(DayUiEvent.OnChapterCheckboxClick(row.toggleStrategy)) },
        )
    }
}
