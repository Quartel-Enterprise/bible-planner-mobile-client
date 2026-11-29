package com.quare.bibleplanner.core.image

/*
 * Why: a picture the ViewModels hand to every UI as plain bytes, so Compose, SwiftUI and React each decode it with
 * their own image type. The size is the upright one (EXIF orientation applied), as each platform draws it.
 */
class EncodedImage(
    val bytes: ByteArray,
    val width: Int,
    val height: Int,
) {
    init {
        require(width > 0 && height > 0) { "An image has a positive size, got ${width}x$height" }
    }

    override fun equals(other: Any?): Boolean = other is EncodedImage &&
        width == other.width &&
        height == other.height &&
        bytes.contentEquals(other.bytes)

    override fun hashCode(): Int = 31 * (31 * bytes.contentHashCode() + width) + height

    override fun toString(): String = "EncodedImage(bytes=${bytes.size}, width=$width, height=$height)"
}
