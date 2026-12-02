package com.quare.bibleplanner.core.provider.platform.di

import com.quare.bibleplanner.core.provider.platform.notification.MacosNotificationPermissionRequester
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionRequester
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module

// Why: empty on purpose; the macOS app binds RequestInAppReview to StoreKit when it starts Koin.
internal actual val platformReviewModule: Module = module {
}

internal actual val platformNotificationPermissionModule: Module = module {
    factoryOf(::MacosNotificationPermissionRequester).bind<NotificationPermissionRequester>()
}
