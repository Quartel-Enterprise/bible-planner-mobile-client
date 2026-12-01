package com.quare.bibleplanner.core.provider.platform.di

import com.quare.bibleplanner.core.provider.platform.domain.usecase.RequestInAppReview
import com.quare.bibleplanner.core.provider.platform.notification.MacosNotificationPermissionRequester
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionRequester
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module

// Why: the macOS app doesn't ask for a Mac App Store review yet, so the request reports that nothing showed.
internal actual val platformReviewModule: Module = module {
    factory<RequestInAppReview> { RequestInAppReview { false } }
}

internal actual val platformNotificationPermissionModule: Module = module {
    factoryOf(::MacosNotificationPermissionRequester).bind<NotificationPermissionRequester>()
}
