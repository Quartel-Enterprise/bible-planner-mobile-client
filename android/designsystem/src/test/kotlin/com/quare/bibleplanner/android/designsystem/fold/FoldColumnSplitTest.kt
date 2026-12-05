package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class FoldColumnSplitTest {
    private val paneSplit = WindowFoldPaneSplit(
        startPaneWidth = 400.dp,
        foldWidth = 20.dp,
    )

    @Test
    fun `GIVEN a start pane with room WHEN splitting the columns THEN the first ends before the hinge`() {
        // Given
        val startColumnMinWidth = 280.dp

        // When
        val columnSplit = paneSplit.toColumnSplit(
            startOffset = 96.dp,
            columnSpacing = 16.dp,
            startColumnMinWidth = startColumnMinWidth,
        )

        // Then
        assertEquals(
            FoldColumnSplit(
                startColumnWidth = 296.dp,
                gap = 36.dp,
            ),
            columnSplit,
        )
    }

    @Test
    fun `GIVEN a first column exactly at its minimum WHEN splitting the columns THEN splits them`() {
        // Given
        val startColumnMinWidth = 296.dp

        // When
        val columnSplit = paneSplit.toColumnSplit(
            startOffset = 96.dp,
            columnSpacing = 16.dp,
            startColumnMinWidth = startColumnMinWidth,
        )

        // Then
        assertEquals(296.dp, columnSplit?.startColumnWidth)
    }

    @Test
    fun `GIVEN a first column under its minimum WHEN splitting the columns THEN keeps the default layout`() {
        // Given
        val startColumnMinWidth = 297.dp

        // When
        val columnSplit = paneSplit.toColumnSplit(
            startOffset = 96.dp,
            columnSpacing = 16.dp,
            startColumnMinWidth = startColumnMinWidth,
        )

        // Then
        assertNull(columnSplit)
    }
}
