package com.quare.bibleplanner.core.provider.supabase

import io.github.jan.supabase.SupabaseClientBuilder

/*
 * Why: the desktop and the web sign in through the browser (JvmSignInStarter, WebSignInStarter), so they have no native
 * sign-in to install.
 */
internal actual fun SupabaseClientBuilder.installNativeSignIn(googleWebClientId: String) {}
