import Observation
import Shared
import SwiftUI

/// Keeps the edit profile ViewModel for the sheet's lifetime and opens the route its actions name.
final class EditProfileScreenModel {
    private let routeExit = RouteExit()
    private let connection = ViewModelConnection<EditProfileViewModel> {
        try NativeViewModels.shared.createEditProfile()
    }

    init() {
        let routeExit = self.routeExit
        connection.watch { viewModel in
            // The shared sheet swaps itself for the name dialog or the photo sheet, as this does.
            [
                viewModel.actionWatcher.observe { action in
                    routeExit.leave { NativeNavigator.shared.navigateReplacingTop(route: action.route) }
                },
            ]
        }
    }

    func send(_ event: EditProfileUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    /// Done or a swipe down: the ViewModel tracks the close and pops the route, or the route pops itself without one.
    func close() {
        routeExit.leave {
            guard let viewModel = connection.viewModel else {
                NativeNavigator.shared.navigateBack()
                return
            }
            viewModel.onEvent(event: EditProfileUiEventOnClose.shared)
        }
    }

    func clear() {
        connection.clear()
    }
}

/// The edit profile sheet: change the name or the photo.
struct EditProfileView: View {
    let model: EditProfileScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = AccountText(localization: localization)
        SheetNavigation(
            title: strings.text("edit_profile_title"),
            doneTitle: strings.text("done"),
            onDone: model.close
        ) {
            List {
                Button {
                    model.send(EditProfileUiEventOnChangeNameClick.shared)
                } label: {
                    Label(strings.text("edit_profile_change_name"), systemImage: "person.text.rectangle")
                }
                Button {
                    model.send(EditProfileUiEventOnChangeImageClick.shared)
                } label: {
                    Label(strings.text("edit_profile_change_image"), systemImage: "camera")
                }
            }
        }
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
    }
}
