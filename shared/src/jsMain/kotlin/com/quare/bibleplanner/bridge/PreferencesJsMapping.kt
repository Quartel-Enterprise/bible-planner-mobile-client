package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import com.quare.bibleplanner.feature.applanguage.presentation.model.AppLanguageUiState
import com.quare.bibleplanner.feature.contactsupport.domain.model.SupportAccountStatusModel
import com.quare.bibleplanner.feature.contactsupport.domain.model.SupportContact
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiState
import com.quare.bibleplanner.feature.themeselection.presentation.model.ThemeSelectionUiState
import software.quare.loadable.valueOrNull

/*
 * Why: the preferences cross into TypeScript as string keys, in one place so every presenter spells them alike: a
 * language as the web's locale tag ("en", "pt-BR", "es"), a theme as "light", "dark" or "system", and a contrast as
 * "standard", "medium" or "high". With the mapping of the preference sheets' presenters, it is kept out of the
 * @JsExport files, so the helpers stay out of the library's exports (where even private names clash).
 */
internal fun String.toLanguageOrNull(): Language? = Language.entries.find { it.toLocaleTag() == this }

// Why: spelled out instead of derived from the enum names, so renaming an entry can't change what the web reads.
internal fun Theme.toKey(): String = when (this) {
    Theme.LIGHT -> "light"
    Theme.DARK -> "dark"
    Theme.SYSTEM -> "system"
}

internal fun String.toThemeOrNull(): Theme? = Theme.entries.find { it.toKey() == this }

internal fun ContrastType.toKey(): String = when (this) {
    ContrastType.Standard -> "standard"
    ContrastType.Medium -> "medium"
    ContrastType.High -> "high"
}

internal fun String.toContrastTypeOrNull(): ContrastType? = ContrastType.entries.find { it.toKey() == this }

internal fun ThemeSelectionUiState.toJs(): JsThemeSelectionState? {
    if (options.isEmpty()) return null
    return JsThemeSelectionState(
        themes = options
            .map { option ->
                JsThemeOption(
                    theme = option.preference.toKey(),
                    isActive = option.isActive,
                )
            }.toTypedArray(),
        isDynamicColorsOn = isMaterialYouToggleOn,
        selectedContrast = selectedContrast.toKey(),
        isSyncEnabled = isSyncEnabled,
        isLoggedIn = isLoggedIn,
    )
}

internal fun AppLanguageUiState.toJs(): JsAppLanguageState = JsAppLanguageState(
    selectedLanguage = selectedLanguage.toLocaleTag(),
    languages = languages.map { it.toLocaleTag() }.toTypedArray(),
    isSyncEnabled = isSyncEnabled,
    isLoggedIn = isLoggedIn,
)

internal fun ContactSupportUiState.toJs(): JsContactSupportState = JsContactSupportState(
    supportEmail = SupportContact.EMAIL,
    appVersion = appVersion,
    platform = when (platform) {
        Platform.Android -> "android"
        Platform.Ios -> "ios"
        is Platform.Desktop -> "desktop"
        Platform.Web -> "web"
    },
    language = selectedLanguage.valueOrNull()?.toLocaleTag(),
    accountEmail = (accountStatusModel as? SupportAccountStatusModel.LoggedIn)?.user?.email,
    subscription = subscriptionStatus.toSubscriptionKey(),
)
