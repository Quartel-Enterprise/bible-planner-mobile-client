package com.quare.bibleplanner.core.image.di

import com.quare.bibleplanner.core.image.ReadEncodedImage
import com.quare.bibleplanner.core.image.ReadEncodedImageImpl
import org.koin.dsl.module

val imageModule = module {
    factory<ReadEncodedImage> { ReadEncodedImageImpl() }
}
