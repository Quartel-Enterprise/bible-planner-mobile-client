package com.quare.bibleplanner.android.feature.day

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.createSegmentedListItemShape
import com.quare.bibleplanner.android.designsystem.list.segmentedListGap
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.feature.day.presentation.model.DayPassageRow
import com.quare.bibleplanner.feature.day.presentation.model.DayUiEvent

// Why: the baseline profile journeys (tools/baseline-profile Journeys.kt) find the chapters by this tag.
private const val DAY_PASSAGES_TAG = "day_passages"
private val passageRowMinHeight = 56.dp
internal val daySectionSpacing = 8.dp

@Composable
internal fun DayPassagesSection(
    rows: List<DayPassageRow>,
    onEvent: (DayUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(daySectionSpacing),
    ) {
        DaySectionTitle(text = stringResource(R.string.day_passages))
        Column(
            modifier = Modifier.testTag(DAY_PASSAGES_TAG),
            verticalArrangement = Arrangement.spacedBy(segmentedListGap),
        ) {
            rows.forEachIndexed { index, row ->
                PassageRow(
                    row = row,
                    shape = createSegmentedListItemShape(
                        index = index,
                        count = rows.size,
                    ),
                    onEvent = onEvent,
                )
            }
        }
    }
}

@Composable
internal fun DaySectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier
            .padding(horizontal = 8.dp)
            .semantics { heading() },
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun PassageRow(
    row: DayPassageRow,
    shape: Shape,
    onEvent: (DayUiEvent) -> Unit,
) {
    val bookName = row.passage.bookId.getBookName()
    val chapter = row.chapter
    val startVerse = chapter?.startVerse
    val endVerse = chapter?.endVerse
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .clickable { onEvent(DayUiEvent.OnChapterClick(row.clickStrategy)) }
                .heightIn(min = passageRowMinHeight)
                // Why: the checkbox brings its own 48dp touch target, which already insets its box from the edge.
                .padding(
                    start = 4.dp,
                    end = 16.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = row.isRead,
                onCheckedChange = { onEvent(DayUiEvent.OnChapterCheckboxClick(row.toggleStrategy)) },
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
            ) {
                Text(
                    text = if (chapter == null) bookName else "$bookName ${chapter.number}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (startVerse != null && endVerse != null) {
                    Text(
                        text = "${stringResource(R.string.day_verses)} $startVerse-$endVerse",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
