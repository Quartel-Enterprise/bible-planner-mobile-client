package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.profile.domain.model.AvatarSource
import com.quare.bibleplanner.core.profile.domain.model.photoBytes
import com.quare.bibleplanner.core.profile.domain.model.photoUrl
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.create
import software.quare.loadable.Loadable
import software.quare.loadable.valueOrNull

/*
 * Why: Loadable is a generic interface from a library the Shared framework doesn't export, which Swift can only cast
 * to by a generated name, so the SwiftUI screens read it through these instead.
 */
object NativeLoadable {
    fun valueOrNull(loadable: Loadable<*>): Any? = loadable.valueOrNull()

    fun isLoading(loadable: Loadable<*>): Boolean = loadable is Loadable.Loading
}

// Why: a photo picked but not uploaded yet is a Kotlin ByteArray, which Swift needs as Data to draw it.
object NativeAvatar {
    fun getPhotoUrl(avatar: AvatarSource): String? = avatar.photoUrl

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    fun getPhotoData(avatar: AvatarSource): NSData? {
        val bytes = avatar.photoBytes ?: return null
        if (bytes.isEmpty()) return null
        return bytes.usePinned { pinned ->
            NSData.create(
                bytes = pinned.addressOf(0),
                length = bytes.size.toULong(),
            )
        }
    }
}
