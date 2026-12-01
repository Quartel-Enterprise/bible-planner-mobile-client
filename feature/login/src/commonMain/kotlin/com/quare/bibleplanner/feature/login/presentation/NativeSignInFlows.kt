package com.quare.bibleplanner.feature.login.presentation

import com.quare.bibleplanner.feature.login.domain.model.LoginProvider

/*
 * Why: a native sign-in (compose-auth on Android and iOS) only starts from a state remembered in a composition, which
 * the ViewModel can't reach. NativeSignInEffect registers how to start each provider's flow here while the login sheet
 * is composed, and NativeSignInStarter starts it, so the click event carries only the provider.
 * Only the main thread touches it: the composition registers and the ViewModel's scope starts.
 */
internal class NativeSignInFlows {
    private var flows: Map<LoginProvider, suspend () -> Unit> = emptyMap()

    fun register(flows: Map<LoginProvider, suspend () -> Unit>) {
        this.flows = flows
    }

    // Why: a sheet leaving after another one registered must not drop the newer sheet's flows.
    fun unregister(flows: Map<LoginProvider, suspend () -> Unit>) {
        if (this.flows === flows) {
            this.flows = emptyMap()
        }
    }

    suspend fun start(provider: LoginProvider) {
        val flow = checkNotNull(flows[provider]) { "No native sign-in is composed for $provider" }
        flow()
    }
}
