package com.quare.bibleplanner.core.provider.platform.di

import org.koin.core.module.Module
import org.koin.dsl.module

// Why: empty on purpose; the macOS app binds RequestInAppReview to StoreKit when it starts Koin.
internal actual val platformReviewModule: Module = module {
}
