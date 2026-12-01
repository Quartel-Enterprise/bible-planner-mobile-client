package com.quare.bibleplanner.core.provider.supabase

import io.github.jan.supabase.SupabaseClientBuilder

// Why: the desktop app signs in through the browser (JvmSignInStarter), so it has no native sign-in to install.
internal actual fun SupabaseClientBuilder.installNativeSignIn(googleWebClientId: String) {}
