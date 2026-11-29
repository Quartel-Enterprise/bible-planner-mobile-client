package com.quare.bibleplanner.feature.verse.share.presentation.utils

import com.quare.bibleplanner.feature.verse.share.presentation.model.ImageSaveResult
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.saveImageToGallery

// Why: the Compose and SwiftUI composers save the card to the photo library through the same FileKit call.
object ShareImageGallery {
    // Why: Swift calls this from the main actor; without @Throws an unexpected failure would terminate the app.
    @Throws(Exception::class)
    suspend fun save(
        imageBytes: ByteArray,
        fileName: String,
    ): ImageSaveResult = FileKit
        .saveImageToGallery(
            bytes = imageBytes,
            filename = fileName,
        ).fold(
            onSuccess = { ImageSaveResult.SAVED },
            onFailure = { ImageSaveResult.FAILED },
        )
}
