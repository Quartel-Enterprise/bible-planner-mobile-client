package com.quare.bibleplanner.image.di

import com.quare.bibleplanner.core.image.AvatarImageCropper
import com.quare.bibleplanner.core.image.ReadEncodedImage
import com.quare.bibleplanner.image.BrowserAvatarImageCropper
import com.quare.bibleplanner.image.BrowserDecodedPhotos
import com.quare.bibleplanner.image.BrowserReadEncodedImage
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

/*
 * Why: loaded over the web graph by the React app's startBiblePlanner(), so only the JS library swaps the Skia photo
 * reader and cropper for the browser's; the Compose web app (wasmJs) keeps the shared ones.
 */
internal val browserImageModule = module {
    singleOf(::BrowserDecodedPhotos)
    factoryOf(::BrowserReadEncodedImage).bind<ReadEncodedImage>()
    factoryOf(::BrowserAvatarImageCropper).bind<AvatarImageCropper>()
}
