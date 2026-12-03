package com.quare.bibleplanner.core.provider.supabase.testing

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
import io.ktor.client.engine.HttpClientEngine

/*
 * Why: the app's SupabaseClient with every plugin it uses, over a fake of the whole project (engine), as the
 * end-to-end tests and the App Store captures run it. The session stays where sessionManager keeps it and Auth never
 * refreshes it on its own, so a run starts and stays signed out unless it signs in.
 */
fun createFakeSupabaseClient(
    supabaseUrl: String,
    supabaseKey: String,
    engine: HttpClientEngine,
    sessionManager: SessionManager,
): SupabaseClient = createSupabaseClient(
    supabaseUrl = supabaseUrl,
    supabaseKey = supabaseKey,
) {
    httpEngine = engine
    install(Auth) {
        this.sessionManager = sessionManager
        enableLifecycleCallbacks = false
    }
    install(Storage)
    install(Postgrest)
    install(Functions)
    install(Realtime)
}
