package com.quare.bibleplanner.core.image

import io.github.vinceglb.filekit.PlatformFile

fun interface ReadEncodedImage {
    suspend operator fun invoke(file: PlatformFile): Result<EncodedImage>
}
