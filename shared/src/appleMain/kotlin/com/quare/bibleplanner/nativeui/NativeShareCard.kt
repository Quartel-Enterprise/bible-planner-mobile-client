package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.model.font.ShareCardFont
import com.quare.bibleplanner.core.utils.toNSData
import com.quare.bibleplanner.feature.verse.share.presentation.mapper.toColors
import com.quare.bibleplanner.feature.verse.share.presentation.mapper.toSwatchArgb
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackgroundUiModel
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardColors
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardCustomColor
import com.quare.bibleplanner.feature.verse.share.presentation.nativecard.ShareCardLogo
import com.quare.bibleplanner.ui.theme.font.fontResource
import org.jetbrains.compose.resources.getFontResourceBytes
import org.jetbrains.compose.resources.getSystemResourceEnvironment
import platform.Foundation.NSData

/*
 * Why: the SwiftUI share card draws what the Compose one does from the same sources: the palette from the shared
 * mapping, and the fonts and the logo from the shared Compose resources, registered with Core Text by Swift.
 */
object NativeShareCard {
    // Why: ShareCardFont's module isn't exported, so the composer lists its choices from here.
    val fonts: List<ShareCardFont> = ShareCardFont.entries

    fun getColors(background: ShareCardBackgroundUiModel): ShareCardColors = background.toColors()

    fun getSwatchArgb(color: ShareCardCustomColor): Long = color.toSwatchArgb()

    // Why: Swift doesn't reach a companion's constants by a stable name, so the custom color's range comes from here.
    val minCustomLightness: Int = ShareCardCustomColor.MIN_LIGHTNESS

    val maxCustomLightness: Int = ShareCardCustomColor.MAX_LIGHTNESS

    // Why: Swift calls these from the main actor; without @Throws a resource read failure would terminate the app.
    @Throws(Exception::class)
    suspend fun loadFont(fontName: String): NSData? {
        val font = ShareCardFont.entries.find { entry -> entry.name == fontName } ?: return null
        return getFontResourceBytes(
            environment = getSystemResourceEnvironment(),
            resource = font.fontResource,
        ).toNSData()
    }

    @Throws(Exception::class)
    suspend fun loadLogo(): NSData = ShareCardLogo.loadImageBytes().toNSData()
}
