import Shared
import SwiftUI

/// Builds the SwiftUI account sheets and dialogs, each with its own screen model.
///
/// Account details and edit profile close through their ViewModel's `OnClose`, on Done and on a swipe down; without a
/// ViewModel the sheet pops its own route. The photo sheet, which the shared UI closes from its own close button without
/// an event, closes the same way on a swipe down. A dialog has no swipe down, so it passes no `onUserDismiss`.
enum AccountScreens {
    static func accountDetails() -> any NativeSheetScreen {
        let model = AccountDetailsScreenModel()
        let screen = SwiftUISheetScreen(
            rootView: AccountDetailsView(model: model),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel, model.close),
            onDispose: model.clear
        )
        screen.profilePaneKind = .accountDetails
        return screen
    }

    static func renameDevice(route: RenameDeviceNavRoute) -> any NativeSheetScreen {
        let model = RenameDeviceScreenModel(route: route)
        let screen = SwiftUISheetScreen(
            rootView: RenameDeviceView(model: model),
            style: .dialog,
            onDispose: model.clear
        )
        model.screenController = screen.viewController
        return screen
    }

    static func editProfile() -> any NativeSheetScreen {
        let model = EditProfileScreenModel()
        return SwiftUISheetScreen(
            rootView: EditProfileView(model: model),
            style: .sheet(detents: [.medium()]),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel, model.close),
            onDispose: model.clear
        )
    }

    static func editName() -> any NativeSheetScreen {
        let model = EditNameScreenModel()
        let screen = SwiftUISheetScreen(
            rootView: EditNameView(model: model),
            style: .dialog,
            onDispose: model.clear
        )
        model.screenController = screen.viewController
        return screen
    }

    static func editPhotoSource() -> any NativeSheetScreen {
        let model = EditPhotoSourceScreenModel(strategy: .photoSource)
        let screen = SwiftUISheetScreen(
            rootView: EditPhotoSourceView(model: model),
            style: .sheet(detents: [.medium()]),
            onUserDismiss: model.close,
            onDispose: model.clear
        )
        model.screenController = screen.viewController
        return screen
    }

    /// The shared UI draws it as a full screen dialog; it stays open under the crop screen and after a change, and
    /// closes itself through the navigator, as the shared entry does.
    static func expandedPhoto() -> any NativeSheetScreen {
        let model = EditPhotoSourceScreenModel(strategy: .expandedPhoto)
        EditPhotoSourceScreenModel.openExpandedPhoto = model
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
        let screen = SwiftUISheetScreen(
            rootView: LogoutView(model: model),
            style: .dialog,
            onDispose: model.clear
        )
        model.screenController = screen.viewController
        return screen
    }

    static func deleteAccount() -> any NativeSheetScreen {
        let model = DeleteAccountScreenModel()
        let screen = SwiftUISheetScreen(
            rootView: DeleteAccountView(model: model),
            style: .sheet(detents: [.large()]),
            canUserDismiss: { model.isIdle },
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(DeleteAccountUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
        model.screenController = screen.viewController
        return screen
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

/// A message an account screen sends as it closes, shown where the user can see it (see `NativeMessage`).
enum AccountMessage {
    static func show(_ text: String, isDismissible: Bool, besides screen: PlatformViewController?) {
        let strings = AccountText(localization: NativeLocalization.current())
        NativeMessage.show(text, isDismissible: isDismissible, buttonTitle: strings.text("ok"), besides: screen)
    }
}
