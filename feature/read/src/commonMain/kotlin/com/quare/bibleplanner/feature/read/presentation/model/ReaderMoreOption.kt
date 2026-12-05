package com.quare.bibleplanner.feature.read.presentation.model

enum class ReaderMoreOption {
    ANNOTATIONS,
    BIBLE_VERSIONS,
    VERTICAL_READING,
    READING_RULER,
    ;

    val key: String
        get() = name.lowercase()
}
