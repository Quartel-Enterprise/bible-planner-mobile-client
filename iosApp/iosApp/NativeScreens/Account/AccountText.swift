import Foundation
import Shared

/// Maps the account screens' state to text in the in-app language.
struct AccountText: Equatable, LocalizedStringTable {
    static let table = "Account"

    let localization: NativeLocalization

    var dates: RelativeDateText {
        RelativeDateText(localization: localization)
    }

    // MARK: Account details

    func loginMethodName(_ method: LoginMethod) -> String {
        switch LoginMethodKind(method) {
        case .google: text("account_details_login_google")
        case .apple: text("account_details_login_apple")
        case .other, nil: text("account_details_login_other")
        }
    }

    func lastLogin(_ info: AccountInfo) -> String {
        guard let instant = info.lastSignInAt else { return text("account_details_value_unknown") }
        return dates.relativeDateTime(
            Date(kotlinEpochMillis: NativeDates.shared.getEpochMillis(instant: instant)),
            representation: NativeDates.shared.getDateRepresentation(instant: instant)
        )
    }

    func createdAt(_ info: AccountInfo) -> String {
        guard let instant = info.createdAt else { return text("account_details_value_unknown") }
        return PlanDate(date: Date(kotlinEpochMillis: NativeDates.shared.getEpochMillis(instant: instant)))
            .mediumText(locale: locale)
    }

    func activeDevices(_ count: Int) -> String {
        format("account_details_devices_active", count)
    }

    /// Where the device was last seen and when, such as "Lisbon, Portugal · 5 min ago".
    func deviceDetail(_ device: DeviceUiModel) -> String {
        let lastActive = dates.relativeTime(device.lastActive)
        guard let location = device.locationLine else { return lastActive }
        return "\(location) · \(lastActive)"
    }

    func accountDetailsMessage(_ message: AccountDetailsMessageKind) -> String {
        switch message {
        case .deviceSignedOut: text("account_details_device_signed_out")
        case .actionError: text("account_details_action_error")
        }
    }

    // MARK: Edit profile

    func editProfileMessage(_ message: EditProfileMessageKind) -> String {
        switch message {
        case .photoSynced: text("edit_profile_photo_synced")
        case .photoRemoved: text("edit_profile_photo_removed")
        case .photoUpdated: text("edit_profile_photo_updated")
        case .photoUnreadable: text("edit_profile_photo_unreadable")
        case .photoTooLarge: text("edit_profile_photo_too_large")
        }
    }

    // MARK: Sign out

    func logoutProgress(_ phase: LogoutPhase) -> String {
        switch LogoutPhaseKind(phase) {
        case .syncing: text("logout_syncing_progress")
        case .endingSession, nil: text("logout_ending_session")
        }
    }

    var logoutPendingChangesMessage: String {
        format("logout_pending_changes_error_message", text("logout_pending_favorites"))
    }

    // MARK: Delete account

    func deleteAccountProgress(_ phase: DeleteAccountPhase) -> String {
        switch DeleteAccountPhaseKind(phase) {
        case .deletingData: text("delete_account_deleting_data")
        case .closingAccount, nil: text("delete_account_closing")
        }
    }

    func subscriptionWarning(_ store: PurchaseStore) -> String {
        let storeName = switch PurchaseStoreKind(store) {
        case .playStore: text("delete_account_store_google_play")
        case .web: text("delete_account_store_web")
        case .appStore, nil: text("delete_account_store_app_store")
        }
        return format("delete_account_subscription_warning", storeName)
    }
}
