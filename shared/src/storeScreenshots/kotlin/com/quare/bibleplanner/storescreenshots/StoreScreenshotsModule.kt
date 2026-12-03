package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.provider.analytics.SilentAnalyticsService
import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import com.quare.bibleplanner.core.provider.supabase.testing.createFakeSupabaseClient
import com.quare.bibleplanner.core.studyunlock.domain.usecase.GatherAdsConsentIfEnabled
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.SessionManager
import org.koin.core.module.Module
import org.koin.dsl.module

private const val SUPABASE_URL = "https://store-screenshots.supabase.co"
private const val SUPABASE_KEY = "store-screenshots-anon-key"

/*
 * Why: what every platform's capture launch swaps in Koin, its storage aside: a fake Supabase (StoreScreenshotsServer),
 * signed out on every launch so a device signed in to a real account never syncs the seed, the seed's clock, silent
 * analytics, and no ads consent form to cover the screen being captured.
 */
internal fun createStoreScreenshotsModule(
    run: StoreScreenshotsRun,
    clock: StoreScreenshotsClock,
): Module = module {
    single<SessionManager> { MemorySessionManager() }
    single<SupabaseClient> {
        createFakeSupabaseClient(
            supabaseUrl = SUPABASE_URL,
            supabaseKey = SUPABASE_KEY,
            engine = StoreScreenshotsServer(getSampleLanguage(run.languageTag)).createEngine(),
            sessionManager = get(),
        )
    }
    single<CurrentTimestampProvider> { clock }
    single<AnalyticsService> { SilentAnalyticsService }
    factory<GatherAdsConsentIfEnabled> { GatherAdsConsentIfEnabled {} }
}
