package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.profile.domain.model.AvatarSource
import com.quare.bibleplanner.core.profile.domain.model.photoBytes
import com.quare.bibleplanner.core.profile.domain.model.photoUrl
import com.quare.bibleplanner.core.utils.toNSData
import platform.Foundation.NSData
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

    fun getPhotoData(avatar: AvatarSource): NSData? = avatar.photoBytes?.takeIf { it.isNotEmpty() }?.toNSData()
}
