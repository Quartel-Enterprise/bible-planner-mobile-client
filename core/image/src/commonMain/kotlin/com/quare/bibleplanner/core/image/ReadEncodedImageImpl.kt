package com.quare.bibleplanner.core.image

import com.quare.bibleplanner.core.utils.suspendRunCatching
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class ReadEncodedImageImpl(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ReadEncodedImage {
    override suspend fun invoke(file: PlatformFile): Result<EncodedImage> = suspendRunCatching {
        withContext(dispatcher) {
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
