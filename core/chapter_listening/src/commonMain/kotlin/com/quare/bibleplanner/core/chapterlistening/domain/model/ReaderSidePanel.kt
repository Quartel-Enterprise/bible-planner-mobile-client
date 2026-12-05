package com.quare.bibleplanner.core.chapterlistening.domain.model

enum class ReaderSidePanel {
    STUDY,
    LISTEN,
    ;

    val key: String
        get() = name.lowercase()
}
