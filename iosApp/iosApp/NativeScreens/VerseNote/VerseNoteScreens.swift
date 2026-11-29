import Shared
import SwiftUI

/// Builds the SwiftUI verse note sheet; a swipe down closes it like the shared sheet's close button, without saving.
enum VerseNoteScreens {
    static func verseNote(route: VerseNoteNavRoute) -> any NativeSheetScreen {
        let model = VerseNoteScreenModel(route: route)
        return SwiftUISheetScreen(
            rootView: VerseNoteView(model: model),
            style: .sheet(detents: [.large()]),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(VerseNoteUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
    }
}
