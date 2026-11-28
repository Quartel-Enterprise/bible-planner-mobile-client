package com.quare.bibleplanner.feature.donation.pixqr.presentation

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals

internal class PixQrCodeTest {
    private val pngSignature = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)

    @Test
    fun `GIVEN the shared resources WHEN loadImageBytes is called THEN it returns the PNG image`() = runTest {
        // Given
        val expectedHeader = pngSignature

        // When
        val bytes = PixQrCode.loadImageBytes()

        // Then
        assertContentEquals(expectedHeader, bytes.copyOfRange(0, expectedHeader.size))
    }
}
