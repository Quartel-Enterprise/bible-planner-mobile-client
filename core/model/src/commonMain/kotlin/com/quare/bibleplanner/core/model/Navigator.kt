package com.quare.bibleplanner.core.model

import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

class Navigator {
    private val _commands: Channel<NavigationCommand> = Channel(Channel.BUFFERED)
    val commands: Flow<NavigationCommand> = _commands.receiveAsFlow()

    fun navigate(route: NavKey) {
        send(NavigationCommand.Navigate(route))
    }

    fun navigateReplacingTop(route: NavKey) {
        send(NavigationCommand.NavigateReplacingTop(route))
    }

    /*
     * Why: swaps one entry in place, so a screen that is not on top (a reader under its player sheet)
     * can be replaced without taking down what is shown over it.
     */
    fun navigateReplacing(
        current: NavKey,
        route: NavKey,
    ) {
        send(
            NavigationCommand.NavigateReplacing(
                current = current,
                route = route,
            ),
        )
    }

    fun navigateBack() {
        send(NavigationCommand.NavigateBack)
    }

    /*
     * Why: a native sheet the user swiped away pops its own route when no ViewModel can; it goes through the same
     * ordered commands, and pops only while that route is on top, so a late call never takes another route with it.
     */
    fun navigateBackFrom(route: NavKey) {
        send(NavigationCommand.NavigateBackFrom(route))
    }

    private fun send(command: NavigationCommand) {
        _commands.trySend(command)
    }
}
