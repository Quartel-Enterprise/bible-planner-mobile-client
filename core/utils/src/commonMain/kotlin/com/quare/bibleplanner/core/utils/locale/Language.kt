package com.quare.bibleplanner.core.utils.locale

enum class Language {
    ENGLISH,
    PORTUGUESE_BRAZIL,
    SPANISH,
}

val Language.isPortugueseBrazil: Boolean get() = this == Language.PORTUGUESE_BRAZIL

// Why: the BCP 47 tag every platform applies the language with (Android, the JVM, iOS) and the web reads it as.
fun Language.toLocaleTag(): String = when (this) {
    Language.ENGLISH -> "en"
    Language.PORTUGUESE_BRAZIL -> "pt-BR"
    Language.SPANISH -> "es"
}
