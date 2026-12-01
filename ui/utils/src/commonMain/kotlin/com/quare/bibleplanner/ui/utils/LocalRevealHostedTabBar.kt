package com.quare.bibleplanner.ui.utils

import androidx.compose.runtime.staticCompositionLocalOf

/*
 * Why: a host whose tab bar hides on scroll only follows the scroll a user drags, so a tab that jumps its list in code
 * (scroll to top, to a week) calls this to bring the hidden bar back. It does nothing where no host provides it.
 */
val LocalRevealHostedTabBar = staticCompositionLocalOf<() -> Unit> { {} }
