package com.quare.bibleplanner.di

import com.quare.bibleplanner.core.provider.language.di.androidLanguageProviderModule
import com.quare.bibleplanner.core.provider.language.di.languageProviderModule
import com.quare.bibleplanner.core.provider.supabase.di.androidSupabaseModule
import com.quare.bibleplanner.feature.applanguage.di.androidAppLanguageModule
import com.quare.bibleplanner.feature.login.di.androidLoginModule
import org.koin.core.module.Module

// Why: one list for the app and the end-to-end flows on a device, so the flows run the graph the app runs.
val androidPlatformModules: List<Module> = listOf(
    androidModule,
    androidAppLanguageModule,
    androidLanguageProviderModule,
    androidLoginModule,
    androidSupabaseModule,
    languageProviderModule,
)
