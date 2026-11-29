package com.quare.bibleplanner.nativeui

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.create
import platform.posix.memcpy

/*
 * Why: Swift sees a Kotlin ByteArray as KotlinByteArray, which it can only read byte by byte, so the SwiftUI screens
 * convert encoded images (a picked photo, a rendered share card) through these in one copy.
 */
object NativeBytes {
    fun toData(bytes: ByteArray): NSData = bytes.toNSData()

    @OptIn(ExperimentalForeignApi::class)
    fun toByteArray(data: NSData): ByteArray {
        val size = data.length.toInt()
        val bytes = ByteArray(size)
        if (size > 0) {
            bytes.usePinned { pinned ->
                memcpy(pinned.addressOf(0), data.bytes, data.length)
            }
        }
        return bytes
    }
}

// Why: addressOf(0) throws on an empty array, so an empty one maps to empty data.
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun ByteArray.toNSData(): NSData = if (isEmpty()) {
    NSData()
} else {
    usePinned { pinned ->
        NSData.create(
            bytes = pinned.addressOf(0),
            length = size.toULong(),
        )
    }
}
