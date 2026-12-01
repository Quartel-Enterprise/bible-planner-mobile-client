package com.quare.bibleplanner.ui.component.adaptive

// Why: a data class, so the same tabs compare equal across recompositions and don't restart effects keyed on them.
data class AppTabBarItem(
    val title: String,
    val symbolName: String,
    val selectedSymbolName: String,
)
