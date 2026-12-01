package com.quare.bibleplanner.feature.editprofile.presentation.content

import androidx.compose.runtime.Composable
import io.github.vinceglb.filekit.PlatformFile

// Why: a Mac has no camera picker to take a photo with, so the camera option does nothing, as on desktop.
@Composable
actual fun rememberCameraPicker(onResult: (PlatformFile?) -> Unit): () -> Unit = {}
