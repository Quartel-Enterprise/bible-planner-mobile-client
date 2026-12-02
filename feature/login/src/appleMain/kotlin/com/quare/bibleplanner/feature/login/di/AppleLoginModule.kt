package com.quare.bibleplanner.feature.login.di

import com.quare.bibleplanner.feature.login.presentation.AddGoogleAccountLauncher
import com.quare.bibleplanner.feature.login.presentation.IdTokenSignIn
import com.quare.bibleplanner.feature.login.presentation.IsGoogleCredentialUnavailable
import com.quare.bibleplanner.feature.login.presentation.NativeSignInStarter
import com.quare.bibleplanner.feature.login.presentation.NoPendingRedirectSignIn
import com.quare.bibleplanner.feature.login.presentation.PendingRedirectSignIn
import com.quare.bibleplanner.feature.login.presentation.SignInStarter
import org.koin.dsl.module

// Why: iOS and macOS both sign in in SwiftUI, with the ID token it hands to IdTokenSignIn.
val appleLoginModule = module {
    factory<SignInStarter> { NativeSignInStarter }
    factory<PendingRedirectSignIn> { NoPendingRedirectSignIn }
    factory<IsGoogleCredentialUnavailable> { IsGoogleCredentialUnavailable { false } }
    factory<AddGoogleAccountLauncher> { AddGoogleAccountLauncher { } }
    factory { IdTokenSignIn(get()) }
}
