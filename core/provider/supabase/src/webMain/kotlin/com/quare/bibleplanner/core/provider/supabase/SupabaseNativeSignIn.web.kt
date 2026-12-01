package com.quare.bibleplanner.core.provider.supabase

import io.github.jan.supabase.SupabaseClientBuilder

// Why: the web app signs in through a redirect to the provider (WebSignInStarter), so it has no native sign-in.
internal actual fun SupabaseClientBuilder.installNativeSignIn(googleWebClientId: String) {}
