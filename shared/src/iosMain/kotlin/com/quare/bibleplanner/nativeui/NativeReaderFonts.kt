package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.model.font.ReaderFont
import com.quare.bibleplanner.core.utils.toNSData
import com.quare.bibleplanner.ui.theme.font.fontResource
import org.jetbrains.compose.resources.getFontResourceBytes
import org.jetbrains.compose.resources.getSystemResourceEnvironment
import platform.Foundation.NSData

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
}
