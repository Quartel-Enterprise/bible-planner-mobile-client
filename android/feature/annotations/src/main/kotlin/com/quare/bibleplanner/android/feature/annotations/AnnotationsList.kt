package com.quare.bibleplanner.android.feature.annotations

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.SegmentedListTitle
import com.quare.bibleplanner.android.designsystem.list.createSegmentedListItemShape
import com.quare.bibleplanner.android.designsystem.list.segmentedListGap
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationGroupUiModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsUiEvent
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.OtherVersionAnnotationsUiModel

private const val OTHER_VERSIONS_KEY = "other-versions"

@Composable
internal fun AnnotationsList(
    groups: List<AnnotationGroupUiModel>,
    otherVersions: List<OtherVersionAnnotationsUiModel>,
    openMenuItemKey: String?,
    isWide: Boolean,
    onEvent: (AnnotationsUiEvent) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        if (otherVersions.isNotEmpty()) {
            item(key = OTHER_VERSIONS_KEY) {
                AnnotationsOtherVersionsCard(
                    otherVersions = otherVersions,
                    isEmptyState = false,
                    onEvent = onEvent,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
        }
        groups.forEachIndexed { groupIndex, group ->
            item(key = "header-$groupIndex-${group.label}") {
                SegmentedListTitle(
                    text = group.label.text(),
                    modifier = Modifier.padding(
                        top = if (groupIndex == 0) 4.dp else 16.dp,
                        bottom = 8.dp,
                    ),
                )
            }
            itemsIndexed(
                items = group.items,
                key = { _, item -> item.key },
            ) { index, item ->
                Surface(
                    shape = createSegmentedListItemShape(
                        index = index,
                        count = group.items.size,
                    ),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (index == 0) 0.dp else segmentedListGap),
                ) {
                    AnnotationItemRow(
                        item = item,
                        isMenuOpen = item.key == openMenuItemKey,
                        isWide = isWide,
                        onEvent = onEvent,
                    )
                }
            }
        }
    }
}
