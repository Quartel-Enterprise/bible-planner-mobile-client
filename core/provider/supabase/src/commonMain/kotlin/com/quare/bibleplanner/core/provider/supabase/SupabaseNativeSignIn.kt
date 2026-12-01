package com.quare.bibleplanner.core.provider.supabase

import io.github.jan.supabase.SupabaseClientBuilder

/*
 * Why: compose-auth's native Google and Apple sign-in only exists on Android and iOS, so each platform decides
 * whether to install it and commonMain never names compose-auth (a target it doesn't publish for still builds).
 */
internal expect fun SupabaseClientBuilder.installNativeSignIn(googleWebClientId: String)
