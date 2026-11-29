package com.quare.bibleplanner.core.image

import com.quare.bibleplanner.core.utils.ioDispatcher
import com.quare.bibleplanner.core.utils.suspendRunCatching
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.size
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

internal class ReadEncodedImageImpl(
    private val dispatcher: CoroutineDispatcher = ioDispatcher,
) : ReadEncodedImage {
    override suspend fun invoke(
        file: PlatformFile,
        maxSizeBytes: Long,
    ): Result<EncodedImage> = suspendRunCatching {
        withContext(dispatcher) {
            if (file.size() > maxSizeBytes) throw ImageTooLargeException()
            val bytes = file.readBytes()
            bytes.readUprightImageSize()?.let { (width, height) ->
                EncodedImage(
                    bytes = bytes,
                    width = width,
                    height = height,
                )
            } ?: throw UnsupportedImageFormatException()
        }
    }
}
