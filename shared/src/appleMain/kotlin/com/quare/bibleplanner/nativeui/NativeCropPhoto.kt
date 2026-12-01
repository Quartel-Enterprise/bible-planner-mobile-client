package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.image.EncodedImage
import com.quare.bibleplanner.core.image.getCircleCoverScale
import com.quare.bibleplanner.feature.editprofile.presentation.model.CropPhotoUiState

/*
 * Why: the crop state carries a generic range and :core:image types the Shared framework doesn't export, so the
 * SwiftUI crop screen reads them through these, with the same cover scale the cropper uses.
 */
object NativeCropPhoto {
    fun getMinZoom(state: CropPhotoUiState): Float = state.zoomRange.start

    fun getMaxZoom(state: CropPhotoUiState): Float = state.zoomRange.endInclusive

    fun getCoverScale(
        image: EncodedImage,
        circleDiameter: Float,
    ): Float = getCircleCoverScale(
        imageWidth = image.width,
        imageHeight = image.height,
        circleDiameter = circleDiameter,
    )
}
