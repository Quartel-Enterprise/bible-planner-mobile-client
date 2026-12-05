import Observation
import SwiftUI

/// The profile's screens that open beside it on a wide window instead of over it, as in the system's Settings.
enum ProfilePaneKind {
    case accountDetails
    case theme
    case appLanguage
    case studySuggestion
}

/// What shows beside the Profile tab on a wide window. One for the app, since the profile and the screen beside it
/// are separate screens the root lays out: the profile marks the row that is open, and closes the open screen before
/// it opens another.
@Observable
final class ProfileSidePane {
    static let shared = ProfileSidePane()

    /// The screen beside the profile, or nil with none.
    var openKind: ProfilePaneKind?
    /// Closes the screen beside the profile, as its own Done button does; nil with none.
    @ObservationIgnored var closeOpenPane: (() -> Void)?

    /// Before the profile opens `kind`: false when it is the screen already beside it, which stays; any other screen
    /// beside it leaves first, so the new one takes the pane instead of covering it as a sheet.
    func willOpen(_ kind: ProfilePaneKind) -> Bool {
        if openKind == kind { return false }
        closeOpenPane?()
        closeOpenPane = nil
        // Already the open screen for a second tap that comes before the root draws it.
        openKind = kind
        return true
    }

    private init() {}
}
