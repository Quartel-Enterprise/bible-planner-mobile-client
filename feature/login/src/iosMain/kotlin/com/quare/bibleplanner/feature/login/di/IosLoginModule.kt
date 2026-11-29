package com.quare.bibleplanner.feature.login.di

import com.quare.bibleplanner.feature.login.presentation.AddGoogleAccountLauncher
import com.quare.bibleplanner.feature.login.presentation.DefaultSignInStarter
import com.quare.bibleplanner.feature.login.presentation.IsGoogleCredentialUnavailable
import com.quare.bibleplanner.feature.login.presentation.NoPendingRedirectSignIn
import com.quare.bibleplanner.feature.login.presentation.PendingRedirectSignIn
import com.quare.bibleplanner.feature.login.presentation.SignInStarter
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module

val iosLoginModule = module {
    factoryOf(::DefaultSignInStarter).bind<SignInStarter>()
    factory<PendingRedirectSignIn> { NoPendingRedirectSignIn }
    factory<IsGoogleCredentialUnavailable> { IsGoogleCredentialUnavailable { false } }
    factory<AddGoogleAccountLauncher> { AddGoogleAccountLauncher { } }
}
