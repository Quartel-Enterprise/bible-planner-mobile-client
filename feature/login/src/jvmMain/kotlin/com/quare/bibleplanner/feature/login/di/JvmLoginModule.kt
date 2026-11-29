package com.quare.bibleplanner.feature.login.di

import com.quare.bibleplanner.feature.login.presentation.AddGoogleAccountLauncher
import com.quare.bibleplanner.feature.login.presentation.DesktopAuthRedirectHtmlSynchronizer
import com.quare.bibleplanner.feature.login.presentation.GetDesktopAuthSuccessHtmlFlow
import com.quare.bibleplanner.feature.login.presentation.GetResourcesAsTextResult
import com.quare.bibleplanner.feature.login.presentation.IsGoogleCredentialUnavailable
import com.quare.bibleplanner.feature.login.presentation.JvmSignInStarter
import com.quare.bibleplanner.feature.login.presentation.NoPendingRedirectSignIn
import com.quare.bibleplanner.feature.login.presentation.PendingRedirectSignIn
import com.quare.bibleplanner.feature.login.presentation.SignInStarter
import com.quare.bibleplanner.feature.login.presentation.factory.DesktopAuthSuccessHtmlFactory
import com.quare.bibleplanner.feature.login.presentation.mapper.LanguageToDesktopAuthSuccessStringsMapper
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module

val jvmLoginModule = module {
    factoryOf(::GetResourcesAsTextResult)
    factoryOf(::LanguageToDesktopAuthSuccessStringsMapper)
    factoryOf(::DesktopAuthSuccessHtmlFactory)
    factoryOf(::GetDesktopAuthSuccessHtmlFlow)
    factoryOf(::DesktopAuthRedirectHtmlSynchronizer)
    factoryOf(::JvmSignInStarter).bind<SignInStarter>()
    factory<PendingRedirectSignIn> { NoPendingRedirectSignIn }
    factory<IsGoogleCredentialUnavailable> { IsGoogleCredentialUnavailable { false } }
    factory<AddGoogleAccountLauncher> { AddGoogleAccountLauncher { } }
}
