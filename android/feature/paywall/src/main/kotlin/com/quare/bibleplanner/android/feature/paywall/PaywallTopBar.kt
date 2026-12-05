package com.quare.bibleplanner.android.feature.paywall

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable

// Why: the title and the crown sit in the page as its hero, so the bar only goes back.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PaywallTopBar(onBackClick: () -> Unit) {
    TopAppBar(
        title = {},
        navigationIcon = { PaywallBackButton(onClick = onBackClick) },
    )
}
