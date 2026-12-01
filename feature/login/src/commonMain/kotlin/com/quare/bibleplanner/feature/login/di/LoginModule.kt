package com.quare.bibleplanner.feature.login.di

import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.feature.login.domain.usecase.IsNewAccount
import com.quare.bibleplanner.feature.login.domain.usecase.IsNewAccountUseCase
import com.quare.bibleplanner.feature.login.presentation.LoginViewModel
import com.quare.bibleplanner.feature.login.presentation.factory.LoginUiStateFactory
import com.quare.bibleplanner.feature.login.presentation.mapper.ThrowableToLoginErrorMapper
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val loginModule = module {
    factoryOf(::IsNewAccountUseCase).bind<IsNewAccount>()
    factoryOf(::LoginUiStateFactory)
    factoryOf(::ThrowableToLoginErrorMapper)
    singleOf(::AppSnackbarController)
    viewModelOf(::LoginViewModel)
}
