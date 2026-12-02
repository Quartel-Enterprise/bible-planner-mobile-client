package com.quare.bibleplanner.review

import com.quare.bibleplanner.core.provider.platform.domain.usecase.RequestInAppReview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.module.Module
import org.koin.dsl.module

// Why: StoreKit's prompt has to be asked for on the main thread, on iOS and on the Mac alike.
internal fun createAppleReviewModule(reviewRequester: AppleReviewRequester): Module = module {
    factory<RequestInAppReview> {
        RequestInAppReview {
            withContext(Dispatchers.Main) { reviewRequester.requestReview() }
        }
    }
}
