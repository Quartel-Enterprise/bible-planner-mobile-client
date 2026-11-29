import Shared
import UIKit

/// Builds the donation sheet and the PIX QR code sheet, each with the model that keeps its ViewModel.
enum DonationScreens {
    static func donation() -> any NativeSheetScreen {
        let model = NativeScreenModel<DonationViewModel, DonationUiState, any DonationUiEvent>(
            { try NativeViewModels.shared.createDonation() },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        model.followState { viewModel, onEach in viewModel.stateWatcher.observe(onEach: onEach) }
        model.followActions { viewModel in
            viewModel.actionWatcher.observe { action in
                // The watcher delivers on the main thread, where UIKit must be used.
                MainActor.assumeIsolated { perform(action) }
            }
        }
        return SwiftUISheetScreen(
            rootView: DonationView(model: model),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(DonationUiEventDismiss.shared)
            },
            onDispose: model.clear
        )
    }

    static func pixQr() -> any NativeSheetScreen {
        let model = NativeScreenModel<PixQrViewModel, Never, any PixQrUiEvent>(
            { try NativeViewModels.shared.createPixQr() },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        let qrImage = PixQrImage()
        model.followActions { viewModel in
            viewModel.actionWatcher.observe { action in
                guard let share = action as? PixQrUiActionShareQrCode else { return }
                // The shared share presents from the topmost controller, which is this sheet.
                Task { @MainActor in await qrImage.share(message: share.message) }
            }
        }
        return SwiftUISheetScreen(
            rootView: PixQrView(qrImage: qrImage, onEvent: model.send),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(PixQrUiEventDismiss.shared)
            },
            onDispose: model.clear
        )
    }

    @MainActor
    private static func perform(_ action: any DonationUiAction) {
        if let copy = action as? DonationUiActionCopy {
            UIPasteboard.general.string = copy.text
        } else if let openUrl = action as? DonationUiActionOpenUrl, let url = URL(string: openUrl.url) {
            UIApplication.shared.open(url)
        }
    }
}
