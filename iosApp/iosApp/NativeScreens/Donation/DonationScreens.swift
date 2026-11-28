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
            onUserDismiss: { model.send(DonationUiEventDismiss.shared) },
            onDispose: model.clear
        )
    }

    static func pixQr() -> any NativeSheetScreen {
        let model = NativeScreenModel<PixQrViewModel, Never, any PixQrUiEvent>(
            { try NativeViewModels.shared.createPixQr() },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        let presenter = NativeSheetPresenter(
            rootView: PixQrView(onEvent: model.send),
            onUserDismiss: { model.send(PixQrUiEventDismiss.shared) }
        )
        model.followActions { [weak presenter] viewModel in
            viewModel.actionWatcher.observe { action in
                guard let share = action as? PixQrUiActionShareQrCode else { return }
                Task { @MainActor in
                    await presentShareSheet(message: share.message, from: presenter?.viewController)
                }
            }
        }
        return SwiftUISheetScreen(presenter: presenter, onDispose: model.clear)
    }

    @MainActor
    private static func perform(_ action: any DonationUiAction) {
        if let copy = action as? DonationUiActionCopy {
            UIPasteboard.general.string = copy.text
        } else if let openUrl = action as? DonationUiActionOpenUrl, let url = URL(string: openUrl.url) {
            UIApplication.shared.open(url)
        }
    }

    /// Shares the QR code with the message the ViewModel builds, from the sheet itself: the window's root is already
    /// presenting the sheet, so the shared `shareContent`, which presents from the root, can't show it here.
    @MainActor
    private static func presentShareSheet(message: String, from host: UIViewController?) async {
        var items: [Any] = [message]
        if let data = try? await NativePixQrImage.shared.load(), let image = UIImage(data: data) {
            items.append(image)
        }
        guard let host, host.presentedViewController == nil else { return }
        let activity = UIActivityViewController(activityItems: items, applicationActivities: nil)
        // An iPad shows it as a popover, which needs an anchor.
        activity.popoverPresentationController?.sourceView = host.view
        activity.popoverPresentationController?.sourceRect = CGRect(
            x: host.view.bounds.midX,
            y: host.view.bounds.midY,
            width: 0,
            height: 0
        )
        host.present(activity, animated: true)
    }
}
