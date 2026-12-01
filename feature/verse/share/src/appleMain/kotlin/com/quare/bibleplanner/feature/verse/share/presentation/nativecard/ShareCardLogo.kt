package com.quare.bibleplanner.feature.verse.share.presentation.nativecard

import bibleplanner.feature.verse.share.generated.resources.Res

// Why: the watermark's logo ships once, in this module's Compose resources, so the SwiftUI card draws the same file.
object ShareCardLogo {
    // Why: Swift calls this from the main actor; without @Throws a resource read failure would terminate the app.
    @Throws(Exception::class)
    suspend fun loadImageBytes(): ByteArray = Res.readBytes(IMAGE_PATH)

    private const val IMAGE_PATH = "drawable/bible_planner_logo.png"
}
