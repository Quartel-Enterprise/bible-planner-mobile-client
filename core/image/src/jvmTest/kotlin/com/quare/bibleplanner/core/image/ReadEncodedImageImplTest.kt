package com.quare.bibleplanner.core.image

import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class ReadEncodedImageImplTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var imageFile: File
    private lateinit var readEncodedImage: ReadEncodedImageImpl

    @BeforeTest
    fun setUp() {
        imageFile = File.createTempFile("decode", ".png").apply { deleteOnExit() }
        readEncodedImage = ReadEncodedImageImpl(dispatcher = testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        imageFile.delete()
    }

    @Test
    fun `GIVEN a png file WHEN reading it THEN returns its bytes with the image size`() = runTest(testDispatcher) {
        // Given
        writePng(
            width = 30,
            height = 20,
        )

        // When
        val image = readEncodedImage(
            file = PlatformFile(imageFile),
            maxSizeBytes = Long.MAX_VALUE,
        ).getOrThrow()

        // Then
        assertContentEquals(imageFile.readBytes(), image.bytes)
        assertEquals(30, image.width)
        assertEquals(20, image.height)
    }

    @Test
    fun `GIVEN an image larger than the display cap WHEN reading it THEN keeps its full size`() =
        runTest(testDispatcher) {
            // Given
            writePng(
                width = 4096,
                height = 3072,
            )

            // When
            val image = readEncodedImage(
                file = PlatformFile(imageFile),
                maxSizeBytes = Long.MAX_VALUE,
            ).getOrThrow()

            // Then
            // Only the Compose decode is capped; the crop works from the original photo
            assertEquals(4096, image.width)
            assertEquals(3072, image.height)
        }

    @Test
    fun `GIVEN a file that is not an image WHEN reading it THEN fails`() = runTest(testDispatcher) {
        // Given
        imageFile.writeText("not an image")

        // When
        val result = readEncodedImage(
            file = PlatformFile(imageFile),
            maxSizeBytes = Long.MAX_VALUE,
        )

        // Then
        assertTrue(result.isFailure)
    }

    @Test
    fun `GIVEN an image larger than the cap WHEN decoding it for Compose THEN scales it down keeping the ratio`() {
        // Given
        writePng(
            width = 4096,
            height = 3072,
        )

        // When
        val bitmap = imageFile.readBytes().decodeCappedImageBitmap()

        // Then
        assertEquals(2048, bitmap.width)
        assertEquals(1536, bitmap.height)
    }

    @Test
    fun `GIVEN an image within the cap WHEN decoding it for Compose THEN keeps its size`() {
        // Given
        writePng(
            width = 30,
            height = 20,
        )

        // When
        val bitmap = imageFile.readBytes().decodeCappedImageBitmap()

        // Then
        assertEquals(30, bitmap.width)
        assertEquals(20, bitmap.height)
    }

    @Test
    fun `GIVEN an image over the size limit WHEN reading it THEN fails as too large`() = runTest(testDispatcher) {
        // Given
        writePng(
            width = 30,
            height = 20,
        )

        // When
        val result = readEncodedImage(
            file = PlatformFile(imageFile),
            maxSizeBytes = imageFile.length() - 1,
        )

        // Then
        assertIs<ImageTooLargeException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN an image exactly at the size limit WHEN reading it THEN reads it`() = runTest(testDispatcher) {
        // Given
        writePng(
            width = 30,
            height = 20,
        )

        // When
        val result = readEncodedImage(
            file = PlatformFile(imageFile),
            maxSizeBytes = imageFile.length(),
        )

        // Then
        assertTrue(result.isSuccess)
    }

    private fun writePng(
        width: Int,
        height: Int,
    ) {
        ImageIO.write(
            BufferedImage(
                width,
                height,
                BufferedImage.TYPE_INT_RGB,
            ),
            "png",
            imageFile,
        )
    }
}
