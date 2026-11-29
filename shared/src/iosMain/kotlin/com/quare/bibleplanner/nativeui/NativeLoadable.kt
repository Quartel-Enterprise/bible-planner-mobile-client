package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.profile.domain.model.AvatarSource
import com.quare.bibleplanner.core.profile.domain.model.photoUrl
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

// Why: AvatarSource.Remote's url is reached through an extension Swift would only see by a generated name.
object NativeAvatar {
    fun getPhotoUrl(avatar: AvatarSource): String? = avatar.photoUrl
}
