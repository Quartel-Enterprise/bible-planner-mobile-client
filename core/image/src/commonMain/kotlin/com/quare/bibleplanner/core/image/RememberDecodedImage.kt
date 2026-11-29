package com.quare.bibleplanner.core.image

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * Why: the ViewModels hold encoded bytes every UI can draw, so Compose decodes them here, off the main thread. A
 * screen calls it once and hands the bitmap to everything that draws the photo. The ViewModel only read the header,
 * so a photo whose pixels don't decode reaches onFailed, for the screen to tell its ViewModel.
 */
@Composable
fun rememberDecodedImage(
    image: EncodedImage,
    onFailed: () -> Unit,
): DecodedImage {
    val currentOnFailed by rememberUpdatedState(onFailed)
    val decoded by produceState<DecodedImage>(initialValue = DecodedImage.Decoding, image) {
        value = DecodedImage.Decoding
        value = suspendRunCatching {
            withContext(Dispatchers.Default) { image.bytes.decodeCappedImageBitmap() }
        }.fold(
            onSuccess = DecodedImage::Ready,
            onFailure = {
                currentOnFailed()
                DecodedImage.Failed
            },
        )
    }
    return decoded
}
