package com.quare.bibleplanner.nativeui

import io.github.vinceglb.filekit.PlatformFile
import platform.Foundation.NSURL

// Why: the SwiftUI photo pickers write the picked image to a file, which the shared crop route reads as a PlatformFile.
object NativePhotoPicker {
    fun createPickedFile(url: NSURL): PlatformFile = PlatformFile(url)
}
