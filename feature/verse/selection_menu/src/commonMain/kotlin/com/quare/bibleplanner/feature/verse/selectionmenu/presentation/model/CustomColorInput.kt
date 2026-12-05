package com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model

enum class CustomColorInput {
    SLIDERS,
    CODE,
    ;

    val key: String
        get() = name.lowercase()
}
