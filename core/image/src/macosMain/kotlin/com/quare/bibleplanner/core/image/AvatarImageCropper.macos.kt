package com.quare.bibleplanner.core.image

// Why: the macOS app doesn't offer the photo crop yet, so a crop fails as an unreadable photo would.
actual fun createAvatarImageCropper(): AvatarImageCropper = AvatarImageCropper { _, _ ->
    throw UnsupportedImageFormatException()
}
