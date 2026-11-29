package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.ui.theme.font.ReaderFont
import com.quare.bibleplanner.ui.theme.font.fontResource
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.compose.resources.getFontResourceBytes
import org.jetbrains.compose.resources.getSystemResourceEnvironment
import platform.Foundation.NSData
import platform.Foundation.create

/*
 * Why: the reader fonts ship once, in the shared Compose resources, so the SwiftUI reader registers the same files
 * with Core Text instead of a copy in the app bundle. Keyed by ReaderFont name, as the reader settings carry it.
 */
object NativeReaderFonts {
    // Why: ReaderFont's module isn't exported, so the reader appearance sheet lists its choices from here.
    val fonts: List<ReaderFont> = ReaderFont.entries

    // Why: Swift calls this from the main actor; without @Throws a resource read failure would terminate the app.
    @Throws(Exception::class)
    suspend fun load(fontName: String): NSData? {
        val resource = ReaderFont.entries.find { font -> font.name == fontName }?.fontResource ?: return null
        return getFontResourceBytes(
            environment = getSystemResourceEnvironment(),
            resource = resource,
        ).toNSData()
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun ByteArray.toNSData(): NSData = if (isEmpty()) {
        NSData()
    } else {
        usePinned { pinned ->
            NSData.create(
                bytes = pinned.addressOf(0),
                length = size.toULong(),
            )
        }
    }
}
