package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.utils.toByteArray
import com.quare.bibleplanner.core.utils.toNSData
import platform.Foundation.NSData

/*
 * Why: Swift sees a Kotlin ByteArray as KotlinByteArray, which it can only read byte by byte, so the SwiftUI screens
 * convert encoded images (a picked photo, a rendered share card) through these in one copy.
 */
object NativeBytes {
    fun toData(bytes: ByteArray): NSData = bytes.toNSData()

    fun toByteArray(data: NSData): ByteArray = data.toByteArray()
}
