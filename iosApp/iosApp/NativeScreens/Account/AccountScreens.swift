import Shared
import SwiftUI

/// Builds the SwiftUI account sheets and dialogs, each with its own screen model.
///
/// A route the shared UI closes from its own close button, without an event, is closed the same way on a swipe down.
/// A dialog has no swipe down, so it passes no `onUserDismiss`.
enum AccountScreens {
    static func accountDetails() -> any NativeSheetScreen {
        let model = AccountDetailsScreenModel()
        return SwiftUISheetScreen(
            rootView: AccountDetailsView(model: model),
            onUserDismiss: model.close,
            onDispose: model.clear
        )
    }

    static func renameDevice(route: RenameDeviceNavRoute) -> any NativeSheetScreen {
        let model = RenameDeviceScreenModel(route: route)
        return SwiftUISheetScreen(
            rootView: RenameDeviceView(model: model),
            style: .dialog,
            onDispose: model.clear
        )
    }

    static func editProfile() -> any NativeSheetScreen {
        let model = EditProfileScreenModel()
        return SwiftUISheetScreen(
            rootView: EditProfileView(model: model),
            style: .sheet(detents: [.medium()]),
            onUserDismiss: model.close,
            onDispose: model.clear
        )
    }

    static func editName() -> any NativeSheetScreen {
        let model = EditNameScreenModel()
        return SwiftUISheetScreen(
            rootView: EditNameView(model: model),
            style: .dialog,
            onDispose: model.clear
        )
    }

    static func editPhotoSource() -> any NativeSheetScreen {
        let model = EditPhotoSourceScreenModel()
        return SwiftUISheetScreen(
            rootView: EditPhotoSourceView(model: model),
            style: .sheet(detents: [.medium()]),
            onUserDismiss: model.close,
            onDispose: model.clear
        )
    }

    /// The shared UI draws it as a full screen dialog; it stays open under the crop screen and after a change, and
    /// closes itself through the navigator, as the shared entry does.
    static func expandedPhoto() -> any NativeSheetScreen {
        let model = EditPhotoSourceScreenModel(staysOpen: true)
        return SwiftUISheetScreen(
            rootView: ExpandedPhotoView(model: model),
            style: .dialog,
            onDispose: model.clear
        )
    }

    static func cropPhoto(route: CropPhotoNavRoute) -> any NativeScreen {
        SwiftUICropPhotoScreen(route: route)
    }

    static func logout() -> any NativeSheetScreen {
        let model = LogoutScreenModel()
        return SwiftUISheetScreen(
            rootView: LogoutView(model: model),
            style: .dialog,
            onDispose: model.clear
        )
    }

    static func deleteAccount() -> any NativeSheetScreen {
        let model = DeleteAccountScreenModel()
        return SwiftUISheetScreen(
            rootView: DeleteAccountView(model: model),
            style: .sheet(detents: [.large()]),
            canUserDismiss: { model.isIdle },
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(DeleteAccountUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
    }

    static func deleteProgress() -> any NativeSheetScreen {
        let model = DeleteProgressScreenModel()
        return SwiftUISheetScreen(
            rootView: DeleteProgressView(model: model),
            style: .dialog,
            onDispose: model.clear
        )
    }
}
