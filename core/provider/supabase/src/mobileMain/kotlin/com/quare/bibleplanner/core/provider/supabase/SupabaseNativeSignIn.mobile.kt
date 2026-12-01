package com.quare.bibleplanner.core.provider.supabase

import io.github.jan.supabase.SupabaseClientBuilder
import io.github.jan.supabase.compose.auth.ComposeAuth
import io.github.jan.supabase.compose.auth.appleNativeLogin
import io.github.jan.supabase.compose.auth.googleNativeLogin

internal actual fun SupabaseClientBuilder.installNativeSignIn(googleWebClientId: String) {
    install(ComposeAuth) {
        googleNativeLogin(googleWebClientId)
        appleNativeLogin()
    }
}
