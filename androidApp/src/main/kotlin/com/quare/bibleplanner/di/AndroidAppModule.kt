package com.quare.bibleplanner.di

import com.quare.bibleplanner.NativeAppRoot
import com.quare.bibleplanner.android.navigation.loadNativeEntryFactories
import com.quare.bibleplanner.core.navigation.RequiredNativeEntryProvider
import com.quare.bibleplanner.nativeui.AndroidAppRoot
import com.quare.bibleplanner.nativeui.AndroidNativeEntryProvider
import com.quare.bibleplanner.notification.AndroidNotificationStringProvider
import com.quare.bibleplanner.notification.NotificationStringProvider
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

// Why: what the app binds on top of :shared's graph, the native root above all; the end-to-end flows bind it too.
internal val androidAppModule: Module = module {
    singleOf(::AndroidNotificationStringProvider).bind<NotificationStringProvider>()
    single<RequiredNativeEntryProvider> { AndroidNativeEntryProvider(loadNativeEntryFactories()) }
    single<NativeAppRoot> { AndroidAppRoot(nativeEntries = get()) }
}
