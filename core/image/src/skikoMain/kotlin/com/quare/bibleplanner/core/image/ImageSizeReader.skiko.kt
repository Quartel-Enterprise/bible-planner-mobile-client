package com.quare.bibleplanner.core.image

import org.jetbrains.skia.Image

// Why: Skia decodes lazily, so this reads the size Compose will draw (orientation applied) without the pixels.
internal actual fun ByteArray.readUprightImageSize(): Pair<Int, Int>? {
    val image = runCatching { Image.makeFromEncoded(this) }.getOrNull() ?: return null
    return try {
        (image.width to image.height).takeIf { (width, height) -> width > 0 && height > 0 }
    } finally {
        image.close()
    }
}
