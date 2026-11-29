package com.quare.bibleplanner.core.image

import io.github.vinceglb.filekit.PlatformFile

fun interface ReadEncodedImage {
    // Why: the bytes stay in the UI state while the screen is open, so a file over maxSizeBytes fails unread.
    suspend operator fun invoke(
        file: PlatformFile,
        maxSizeBytes: Long,
    ): Result<EncodedImage>
}
