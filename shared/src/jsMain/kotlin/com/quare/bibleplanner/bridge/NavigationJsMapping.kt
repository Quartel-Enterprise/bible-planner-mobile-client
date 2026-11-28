package com.quare.bibleplanner.bridge

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.AppLanguageNavRoute
import com.quare.bibleplanner.core.model.route.ContactSupportNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DeleteNotesRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.ThemeNavRoute

// Why: kept out of the @JsExport file, so the helper stays out of the library's exports.
internal fun NavKey.toJsRoute(): JsRoute = JsRoute(
    id = toString(),
    kind = when (this) {
        MainNavRoute -> "main"
        is DayNavRoute -> "day"
        is DeleteNotesRoute -> "delete_notes"
        ThemeNavRoute -> "theme"
        AppLanguageNavRoute -> "app_language"
        ContactSupportNavRoute -> "contact_support"
        else -> "unsupported"
    },
    day = (this as? DayNavRoute)?.let(::JsDayRoute),
    deleteNotes = (this as? DeleteNotesRoute)?.let(::JsDeleteNotesRoute),
)
