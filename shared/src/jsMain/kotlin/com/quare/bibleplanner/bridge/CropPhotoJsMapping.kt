package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.feature.editprofile.presentation.model.CropPhotoUiState
import com.quare.bibleplanner.feature.editprofile.presentation.model.ImageResult
import com.quare.bibleplanner.image.BrowserDecodedPhotos
import io.github.vinceglb.filekit.ExperimentalFileKitApi
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.WebFile
import org.w3c.files.File

/*
 * Why: the mapping of the photo presenters (CropPhotoPresenter, the picked file ProfilePhotoPresenter sends) lives in a
 * file that isn't @JsExport, so its helpers stay out of the library's exports.
 */
internal fun CropPhotoUiState.toJs(photos: BrowserDecodedPhotos): JsCropPhotoState {
    val loaded = (image as? ImageResult.Loaded)?.image
    return JsCropPhotoState(
        status = when (image) {
            ImageResult.Loading -> "loading"
            is ImageResult.Loaded -> "loaded"
            ImageResult.Failed -> "failed"
        },
        imageUrl = loaded?.bytes?.let(photos::findUrl),
        imageWidth = loaded?.width ?: 0,
        imageHeight = loaded?.height ?: 0,
        zoom = zoom.toDouble(),
        minZoom = zoomRange.start.toDouble(),
        maxZoom = zoomRange.endInclusive.toDouble(),
        offsetX = offsetX.toDouble(),
        offsetY = offsetY.toDouble(),
        rotationDegrees = orientation.rotationDegrees,
        horizontalScale = orientation.horizontalScale.toDouble(),
        verticalScale = orientation.verticalScale.toDouble(),
    )
}

// Why: the browser File the web's file input picked, as the PlatformFile FileKit's own web picker hands over.
@OptIn(ExperimentalFileKitApi::class)
internal fun File.toPlatformFile(): PlatformFile = PlatformFile(WebFile.FileWrapper(asDynamic()))
