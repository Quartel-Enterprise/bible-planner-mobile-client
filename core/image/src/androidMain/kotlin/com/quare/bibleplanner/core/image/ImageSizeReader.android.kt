package com.quare.bibleplanner.core.image

import android.graphics.BitmapFactory

internal actual fun ByteArray.readUprightImageSize(): Pair<Int, Int>? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(this, 0, size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    return if (isExifQuarterTurned()) {
        bounds.outHeight to bounds.outWidth
    } else {
        bounds.outWidth to bounds.outHeight
    }
}
