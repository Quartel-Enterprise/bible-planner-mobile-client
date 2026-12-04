package com.quare.bibleplanner.android.designsystem.list

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SegmentedListShapesTest {
    @Test
    fun `GIVEN a single row WHEN getting its shape THEN every corner is an outer corner`() {
        // Given
        val count = 1

        // When
        val shape = createSegmentedListItemShape(
            index = 0,
            count = count,
        )

        // Then
        assertEquals(RoundedCornerShape(OUTER.dp), shape)
    }

    @Test
    fun `GIVEN three rows WHEN getting each shape THEN only the corners on the edge of the group are outer corners`() {
        // Given
        val count = 3

        // When
        val shapes = List(count) { index ->
            createSegmentedListItemShape(
                index = index,
                count = count,
            )
        }

        // Then
        assertEquals(
            listOf(
                RoundedCornerShape(
                    topStart = OUTER.dp,
                    topEnd = OUTER.dp,
                    bottomEnd = INNER.dp,
                    bottomStart = INNER.dp,
                ),
                RoundedCornerShape(INNER.dp),
                RoundedCornerShape(
                    topStart = INNER.dp,
                    topEnd = INNER.dp,
                    bottomEnd = OUTER.dp,
                    bottomStart = OUTER.dp,
                ),
            ),
            shapes,
        )
    }

    private companion object {
        const val OUTER = 20
        const val INNER = 6
    }
}
