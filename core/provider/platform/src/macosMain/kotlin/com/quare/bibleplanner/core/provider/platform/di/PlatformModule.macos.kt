package com.quare.bibleplanner.core.provider.platform.di

import com.quare.bibleplanner.core.provider.platform.domain.usecase.RequestInAppReview
import org.koin.core.module.Module
import org.koin.dsl.module

// Why: the macOS app doesn't ask for a Mac App Store review yet, so the request reports that nothing showed.
internal actual val platformReviewModule: Module = module {
    factory<RequestInAppReview> { RequestInAppReview { false } }
}
