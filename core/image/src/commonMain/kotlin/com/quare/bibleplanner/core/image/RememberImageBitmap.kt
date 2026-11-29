package com.quare.bibleplanner.core.image

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * Why: the ViewModels hold encoded bytes every UI can draw, so Compose decodes them here, off the main thread. It is
 * null until decoded (or when the bytes can't be), and a new image keeps the previous one shown until it is decoded,
 * as when the ViewModel swapped in a decoded bitmap.
 */
@Composable
fun rememberImageBitmap(image: EncodedImage): ImageBitmap? {
    val bitmap by produceState(initialValue = LastDecodedImage.findOrNull(image), image) {
        value = LastDecodedImage.findOrNull(image) ?: decode(image)
    }
    return bitmap
}

private suspend fun decode(image: EncodedImage): ImageBitmap? {
    val bitmap = suspendRunCatching {
        withContext(Dispatchers.Default) { image.bytes.decodeCappedImageBitmap() }
    }.getOrNull() ?: return null
    LastDecodedImage.put(image, bitmap)
    return bitmap
}

/*
 * Why: the card and its swatch draw the same photo, and a recreated activity composes them again, so they reuse one
 * decode and show it on their first frame, as when the ViewModel held the bitmap. Only the main thread touches it.
 */
private object LastDecodedImage {
    private var image: EncodedImage? = null
    private var bitmap: ImageBitmap? = null

    fun findOrNull(image: EncodedImage): ImageBitmap? = bitmap?.takeIf { isSame(image) }

    fun put(
        image: EncodedImage,
        bitmap: ImageBitmap,
    ) {
        this.image = image
        this.bitmap = bitmap
    }

    // Why: the same bytes arrive in the same array, so this skips comparing megabytes on every composition.
    private fun isSame(image: EncodedImage): Boolean = this.image === image || this.image == image
}
