package com.quare.bibleplanner.feature.editprofile.presentation.model

import com.quare.bibleplanner.core.image.EncodedImage

sealed interface ImageResult {
    data object Loading : ImageResult

    // Why: the photo's encoded bytes and upright size, so each UI decodes it into its own image type.
    data class Loaded(
        val image: EncodedImage,
    ) : ImageResult

    data object Failed : ImageResult
}
