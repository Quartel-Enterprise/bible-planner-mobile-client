import Foundation
import Shared

/*
 * Kotlin enums reach Swift as classes, so these Swift enums mirror them by `name` to get exhaustive switches.
 */

enum LoginProviderKind: String {
    case google = "GOOGLE"
    case apple = "APPLE"

    init?(_ provider: LoginProvider) {
        self.init(rawValue: provider.name)
    }
}

enum LoginErrorKind: String {
    case connection = "CONNECTION"
    case emailRequired = "EMAIL_REQUIRED"
    case generic = "GENERIC"

    init?(_ error: LoginError) {
        self.init(rawValue: error.name)
    }
}

enum LoginResultKind: String {
    case success = "SUCCESS"
    case error = "ERROR"

    init?(_ message: LoginResultMessage) {
        self.init(rawValue: message.name)
    }
}

/// `LoginWarningReason` is a sealed interface, which Swift sees as a protocol, so it's read by its stable `key`.
enum LoginWarningReasonKind: String {
    case purchase
    case dayStudy = "day_study"
    case chapterStudy = "chapter_study"
    case aiChat = "ai_chat"
    case chapterListening = "chapter_listening"
    case theme = "preferences_theme"
    case language = "preferences_language"
    case studySuggestion = "preferences_study_suggestion"
}

/// Maps the login sheet, the login warning and the login sync nudge to text in the in-app language.
struct LoginText: Equatable, LocalizedStringTable {
    static let table = "Login"

    let localization: NativeLocalization

    func errorMessage(_ error: LoginErrorKind) -> String {
        switch error {
        case .connection: text("error_connection")
        case .emailRequired: text("error_email_required")
        case .generic: text("error_try_again_later")
        }
    }

    func resultMessage(_ result: LoginResultKind) -> String {
        switch result {
        case .success: text("result_success")
        case .error: text("result_error")
        }
    }

    func warningMessage(_ reason: LoginWarningReasonKind) -> String {
        switch reason {
        case .purchase: text("warning_message_purchase")
        case .dayStudy, .chapterStudy: text("warning_message_day_study")
        case .aiChat: text("warning_message_ai_chat")
        case .chapterListening: text("warning_message_chapter_listening")
        case .theme: text("warning_message_theme")
        case .language: text("warning_message_language")
        case .studySuggestion: text("warning_message_study_suggestion")
        }
    }

    /// The agreement under the sign-in buttons, with the terms and the privacy policy as links.
    var termsAgreement: AttributedString {
        var terms = AttributedString(text("terms_of_service"))
        terms.link = URL(string: LegalUrl.shared.TERMS_OF_SERVICE)
        var privacy = AttributedString(text("privacy_policy"))
        privacy.link = URL(string: LegalUrl.shared.PRIVACY_POLICY)
        return AttributedString(text("terms_part_1")) + terms + AttributedString(text("terms_part_2")) + privacy
            + AttributedString(text("terms_part_3"))
    }
}
