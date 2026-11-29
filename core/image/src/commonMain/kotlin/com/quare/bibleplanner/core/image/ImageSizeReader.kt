package com.quare.bibleplanner.core.image

// Why: reads only the header, so a ViewModel learns the photo's size without holding its pixels.
internal expect fun ByteArray.readUprightImageSize(): Pair<Int, Int>?
