import Shared

/*
 * Kotlin enums reach Swift as classes, so these Swift enums mirror them by `name` to get exhaustive switches.
 */

enum LoginMethodKind: String {
    case google = "GOOGLE"
    case apple = "APPLE"
    case other = "OTHER"

    init?(_ method: LoginMethod) {
        self.init(rawValue: method.name)
    }
}

enum DeviceFormFactorKind: String {
    case phone = "PHONE"
    case tablet = "TABLET"
    case computer = "COMPUTER"
    case unknown = "UNKNOWN"

    init?(_ formFactor: DeviceFormFactor) {
        self.init(rawValue: formFactor.name)
    }
}

enum AccountDetailsMessageKind: String {
    case deviceSignedOut = "DEVICE_SIGNED_OUT"
    case actionError = "ACTION_ERROR"

    init?(_ message: AccountDetailsMessage) {
        self.init(rawValue: message.name)
    }
}

enum EditProfileMessageKind: String {
    case photoSynced = "PHOTO_SYNCED"
    case photoRemoved = "PHOTO_REMOVED"
    case photoUpdated = "PHOTO_UPDATED"
    case photoUnreadable = "PHOTO_UNREADABLE"
    case photoTooLarge = "PHOTO_TOO_LARGE"

    init?(_ message: EditProfileMessage) {
        self.init(rawValue: message.name)
    }

    /// The photo sheet closes along with these, so they show on the root's snackbar instead of in the sheet.
    var isShownAfterClosing: Bool {
        switch self {
        case .photoSynced, .photoRemoved, .photoUpdated: true
        case .photoUnreadable, .photoTooLarge: false
        }
    }
}

enum LogoutPhaseKind: String {
    case syncing = "SYNCING"
    case endingSession = "ENDING_SESSION"

    init?(_ phase: LogoutPhase) {
        self.init(rawValue: phase.name)
    }
}

enum DeleteAccountPhaseKind: String {
    case deletingData = "DELETING_DATA"
    case closingAccount = "CLOSING_ACCOUNT"

    init?(_ phase: DeleteAccountPhase) {
        self.init(rawValue: phase.name)
    }
}

enum PurchaseStoreKind: String {
    case appStore = "APP_STORE"
    case playStore = "PLAY_STORE"
    case web = "WEB"

    init?(_ store: PurchaseStore) {
        self.init(rawValue: store.name)
    }
}
