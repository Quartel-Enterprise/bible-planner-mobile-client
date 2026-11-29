package com.quare.bibleplanner.core.image

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class EncodedImageTest {
    @Test
    fun `GIVEN two images with the same bytes in different arrays WHEN comparing them THEN they are equal`() {
        // Given
        val image = EncodedImage(
            bytes = byteArrayOf(1, 2, 3),
            width = 2,
            height = 1,
        )
        val copy = EncodedImage(
            bytes = byteArrayOf(1, 2, 3),
            width = 2,
            height = 1,
        )

        // When
        val hashCodes = image.hashCode() to copy.hashCode()

        // Then
        assertEquals(image, copy)
        assertEquals(hashCodes.first, hashCodes.second)
    }

    @Test
    fun `GIVEN two images with different bytes WHEN comparing them THEN they differ`() {
        // Given
        val image = EncodedImage(
            bytes = byteArrayOf(1, 2, 3),
            width = 2,
            height = 1,
        )

        // When
        val other = EncodedImage(
            bytes = byteArrayOf(1, 2, 4),
            width = 2,
            height = 1,
        )

        // Then
        assertNotEquals(image, other)
    }
}
