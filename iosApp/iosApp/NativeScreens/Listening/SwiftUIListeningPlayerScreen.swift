import Observation
import Shared
import SwiftUI
#if os(iOS)
import UIKit
#endif

/// Keeps the listening player's ViewModel for the lifetime of the sheet, or of the pane beside the reader, and follows
/// its state.
@Observable
final class ListeningPlayerScreenModel {
    private(set) var state: ChapterListeningPlayerUiState?
    /// The last chapter that played, so the sheet keeps its content while it slides away after listening stops.
    private(set) var player: ListeningPlayerUiModel?

    @ObservationIgnored private var holder: ViewModelHolder<ChapterListeningPlayerViewModel>?
    @ObservationIgnored private var watches: [any Watch] = []

    /// `isEmbedded` is the player in the pane beside the reader, whose ViewModel never navigates; the sheet's closes
    /// its route when listening stops.
    init(isEmbedded: Bool = false) {
        // Koin only fails here on a wiring bug; the sheet then stays on its loading state instead of crashing.
        let viewModels = NativeViewModels.shared
        guard let holder = try? (isEmbedded ? viewModels.createEmbeddedListeningPlayer() : viewModels.createListeningPlayer())
        else { return }
        self.holder = holder
        // The player's ViewModel has no UiAction: it closes itself through the shared back stack.
        watches = [
            holder.viewModel.stateWatcher.observe { [weak self] state in
                self?.state = state
                if let player = state.player {
                    self?.player = player
                }
            },
        ]
    }

    func send(_ event: any ChapterListeningPlayerUiEvent) {
        holder?.viewModel.onEvent(event: event)
    }

    func clear() {
        watches.forEach { $0.cancel() }
        watches = []
        holder?.clear()
        holder = nil
    }
}

/// Hosts the player sheet in place of the shared player entry. The entry takes no room: its view controller only
/// presents the native sheet, and the shared sheet scene waits for `dismissSheet` before it lets the entry go.
final class SwiftUIListeningPlayerScreen: NativeListeningPlayerScreen {
    let viewController: PlatformViewController
    private let presenter: ListeningPlayerPresenter
    private let model: ListeningPlayerScreenModel

    init() {
        let model = ListeningPlayerScreenModel()
        self.model = model
        presenter = ListeningPlayerPresenter(model: model)
        viewController = presenter
    }

    func presentSheet() {
        presenter.presentSheet()
    }

    func dismissSheet(onDismissed: @escaping () -> Void) {
        presenter.dismissSheet(onDismissed)
    }

    func dispose() {
        presenter.dismissSheet {}
        model.clear()
    }
}

#if os(iOS)
/// Presents the player as a page sheet once its point-sized view is on screen, and tells the ViewModel when the
/// person swipes it away.
private final class ListeningPlayerPresenter: UIViewController, UIAdaptivePresentationControllerDelegate {
    private let model: ListeningPlayerScreenModel
    private var sheet: UIViewController?
    /// Whether the sheet should show: false from a dismissal on, until the shared sheet scene brings it back.
    private var wantsSheet = true
    /// The callers waiting for the sheet to finish sliding away; each one is called exactly once.
    private var dismissCallbacks: [() -> Void] = []

    init(model: ListeningPlayerScreenModel) {
        self.model = model
        super.init(nibName: nil, bundle: nil)
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    override func viewDidAppear(_ animated: Bool) {
        super.viewDidAppear(animated)
        if wantsSheet {
            presentSheet()
        }
    }

    func presentSheet() {
        wantsSheet = true
        // A sheet still sliding away comes back once it is gone, in `finishDismissal`.
        guard sheet == nil, viewIfLoaded?.window != nil else { return }
        let hostingController = UIHostingController(rootView: ListeningPlayerView(model: model))
        hostingController.modalPresentationStyle = .pageSheet
        if let sheetController = hostingController.sheetPresentationController {
            sheetController.detents = [.medium(), .large()]
            sheetController.prefersGrabberVisible = true
        }
        hostingController.presentationController?.delegate = self
        present(hostingController, animated: true) { [weak self] in
            self?.presentationDidFinish()
        }
        // UIKit refuses while something else is presented; the sheet then stays unset, so a later call can retry.
        if presentedViewController === hostingController {
            sheet = hostingController
        }
    }

    func dismissSheet(_ onDismissed: @escaping () -> Void) {
        wantsSheet = false
        guard let sheet, sheet.presentingViewController != nil else {
            self.sheet = nil
            onDismissed()
            return
        }
        dismissCallbacks.append(onDismissed)
        // A dismissal already under way calls every waiting caller when it ends.
        guard dismissCallbacks.count == 1 else { return }
        // UIKit ignores a dismissal while the sheet still slides in, so it starts once the sheet is in.
        guard !sheet.isBeingPresented else { return }
        startDismissal(of: sheet)
    }

    func presentationControllerDidDismiss(_ presentationController: UIPresentationController) {
        wantsSheet = false
        // Pops the player's entry, whose exit then finds the sheet already gone.
        model.send(ChapterListeningPlayerUiEventOnDismiss.shared)
        // Also ends a dismissal asked for while the person was swiping the sheet away.
        finishDismissal()
    }

    private func presentationDidFinish() {
        guard !dismissCallbacks.isEmpty, let sheet else { return }
        startDismissal(of: sheet)
    }

    private func startDismissal(of sheet: UIViewController) {
        sheet.dismiss(animated: true) { [weak self] in
            // A swipe may have ended this dismissal already and a new sheet come in since; that one stays.
            guard let self, self.sheet == nil || self.sheet === sheet else { return }
            self.finishDismissal()
        }
    }

    /// Runs once the sheet is gone, however it went; a second run finds no one waiting.
    private func finishDismissal() {
        sheet = nil
        let callbacks = dismissCallbacks
        dismissCallbacks = []
        callbacks.forEach { $0() }
        if wantsSheet {
            presentSheet()
        }
    }
}

#else
/// Presents the player as a sheet of the window once its point-sized view is on screen; the player closes it through
/// its own Done button or Escape, which reach the ViewModel.
private final class ListeningPlayerPresenter: NSViewController {
    private let model: ListeningPlayerScreenModel
    private var sheet: NSViewController?
    /// Whether the sheet should show: false from a dismissal on, until the shared sheet scene brings it back.
    private var wantsSheet = true

    init(model: ListeningPlayerScreenModel) {
        self.model = model
        super.init(nibName: nil, bundle: nil)
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    override func loadView() {
        view = NSView()
    }

    override func viewDidAppear() {
        super.viewDidAppear()
        if wantsSheet {
            presentSheet()
        }
    }

    func presentSheet() {
        wantsSheet = true
        guard sheet == nil, viewIfLoaded?.window != nil else { return }
        // Sized and with its toolbar bridged as the other sheets, so its Done button shows.
        let hostingController = SheetHostingController.sheet(
            rootView: ListeningPlayerView(model: model),
            height: SheetDetent.large().height
        )
        // Escape closes it the way a swipe down does on iOS.
        hostingController.onCancel = { [weak self] in
            guard let self, self.wantsSheet else { return }
            self.model.send(ChapterListeningPlayerUiEventOnDismiss.shared)
        }
        sheet = hostingController
        presentAsSheet(hostingController)
    }

    func dismissSheet(_ onDismissed: @escaping () -> Void) {
        wantsSheet = false
        if let sheet, sheet.presentingViewController != nil {
            dismiss(sheet)
        }
        sheet = nil
        // AppKit ends the sheet at once; the caller still hears of it on the next turn, as after UIKit's slide.
        DispatchQueue.main.async(execute: onDismissed)
    }
}
#endif
