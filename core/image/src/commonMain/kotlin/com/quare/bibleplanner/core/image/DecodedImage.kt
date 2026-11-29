package com.quare.bibleplanner.core.image

import androidx.compose.ui.graphics.ImageBitmap

sealed interface DecodedImage {
    val bitmapOrNull: ImageBitmap?
        get() = (this as? Ready)?.bitmap

    data object Decoding : DecodedImage

    data class Ready(
        val bitmap: ImageBitmap,
    ) : DecodedImage

    data object Failed : DecodedImage
}
