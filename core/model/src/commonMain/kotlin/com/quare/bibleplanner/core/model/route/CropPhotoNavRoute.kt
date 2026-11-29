package com.quare.bibleplanner.core.model.route

import com.quare.bibleplanner.core.model.navigation.OneShotRoute
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.serialization.Serializable

@Serializable
data class CropPhotoNavRoute(
    val file: PlatformFile,
) : NavRoute,
    OneShotRoute
