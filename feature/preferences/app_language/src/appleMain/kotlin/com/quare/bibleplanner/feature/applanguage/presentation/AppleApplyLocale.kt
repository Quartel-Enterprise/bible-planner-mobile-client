package com.quare.bibleplanner.feature.applanguage.presentation

import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import com.quare.bibleplanner.feature.applanguage.domain.ApplyLocale
import platform.Foundation.NSUserDefaults

internal class AppleApplyLocale : ApplyLocale {
    override fun invoke(language: Language) {
        NSUserDefaults.standardUserDefaults.setObject(
            listOf(language.toLocaleTag()),
            forKey = "AppleLanguages",
        )
        NSUserDefaults.standardUserDefaults.synchronize()
    }
}
