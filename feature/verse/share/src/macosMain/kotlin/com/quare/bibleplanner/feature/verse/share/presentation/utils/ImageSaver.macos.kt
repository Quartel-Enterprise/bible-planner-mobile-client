package com.quare.bibleplanner.feature.verse.share.presentation.utils

import androidx.compose.runtime.Composable
import com.quare.bibleplanner.feature.verse.share.presentation.model.ImageSaveResult

// Why: the macOS app draws its screens in SwiftUI, so the Compose composer that saves through this never shows.
@Composable
actual fun rememberImageSaver(onResult: (ImageSaveResult) -> Unit): (imageBytes: ByteArray, fileName: String) -> Unit =
    { _, _ -> onResult(ImageSaveResult.FAILED) }
